package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository {

    private static final String URL = "jdbc:postgresql://localhost:5432/transaction_pos?reWriteBatchedInserts=true";

    private static final String USER = "root";
    private static final String PASSWORD = "root";
    private static final String FIND_BY_ORIGIN_NAME_SQL = """
            SELECT
                step,
                transaction_type,
                amount,
                origin_name,
                origin_old_balance,
                origin_new_balance,
                recipient_name,
                recipient_old_balance,
                recipient_new_balance,
                is_fraud,
                is_flagged_fraud
            FROM transactions
            WHERE origin_name = ?
            ORDER BY step DESC
            LIMIT 1
            """;

    private static final String SAVE_TRANSACTION_SQL = """
            INSERT INTO transactions (
                step,
                transaction_type,
                amount,
                origin_name,
                origin_old_balance,
                origin_new_balance,
                recipient_name,
                recipient_old_balance,
                recipient_new_balance,
                is_fraud,
                is_flagged_fraud
            ) VALUES (?, ?::transaction_type_enum, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    public static final int BATCH_SIZE = 1_000;

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public TransactionSQLRepository() {
    }

    @Override
    public Optional<Transaction> findByOriginName(String name) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(FIND_BY_ORIGIN_NAME_SQL)) {

            stmt.setString(1, name);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToTransaction(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao buscar item no banco", e);
        }

        return Optional.empty();

    }

    @Override
    public void save(Transaction transaction) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(SAVE_TRANSACTION_SQL)) {

            bindTransaction(stmt, transaction);

            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao salvar transação", e);
        }
    }

    @Override
    public void saveBatch(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            return;
        }

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(SAVE_TRANSACTION_SQL)) {

            conn.setAutoCommit(false);

            try {
                long count = 0L;

                for (Transaction transaction : transactions) {
                    bindTransaction(stmt, transaction);
                    stmt.addBatch();
                    //IO.println("Saving Transaction: " + transaction.step() + " - " + transaction.origin().name() + " -> " + transaction.recipient().name());

                    count++;

                    if (count % BATCH_SIZE == 0) {
                        stmt.executeBatch();
                        conn.commit();
                        //IO.println("JDBC Batch of 1000 transactions saved.");
                    }
                }

                stmt.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw new RuntimeException("Erro ao salvar lote de transações", e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erro ao salvar lote de transações", e);
        }
    }

    private Transaction mapResultSetToTransaction(ResultSet resultSet) throws SQLException {
        TransactionCustomer origin = new TransactionCustomer(
                resultSet.getString("origin_name"),
                getBigDecimal(resultSet, "origin_old_balance"),
                getBigDecimal(resultSet, "origin_new_balance")
        );

        TransactionCustomer recipient = new TransactionCustomer(
                resultSet.getString("recipient_name"),
                getBigDecimal(resultSet, "recipient_old_balance"),
                getBigDecimal(resultSet, "recipient_new_balance")
        );

        return new Transaction(
                resultSet.getLong("step"),
                TransactionType.valueOf(resultSet.getString("transaction_type")),
                getBigDecimal(resultSet, "amount"),
                origin,
                recipient,
                resultSet.getBoolean("is_fraud"),
                resultSet.getBoolean("is_flagged_fraud")
        );
    }

    private BigDecimal getBigDecimal(ResultSet resultSet, String columnName) throws SQLException {
        return resultSet.getBigDecimal(columnName);
    }

    private void bindTransaction(PreparedStatement stmt, Transaction transaction) throws SQLException {
        stmt.setLong(1, transaction.step());
        stmt.setString(2, transaction.type().name());
        stmt.setBigDecimal(3, transaction.amount());
        stmt.setString(4, transaction.origin().name());
        stmt.setBigDecimal(5, transaction.origin().oldBalance());
        stmt.setBigDecimal(6, transaction.origin().newBalance());
        stmt.setString(7, transaction.recipient().name());
        stmt.setBigDecimal(8, transaction.recipient().oldBalance());
        stmt.setBigDecimal(9, transaction.recipient().newBalance());
        stmt.setBoolean(10, transaction.isFraud());
        stmt.setBoolean(11, transaction.isFlaggedFraud());
    }
}
