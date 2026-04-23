package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class TransactionSQLRepository implements TransactionRepository {

    private static final String URL = "jdbc:postgresql://localhost:5432/transaction_pos";
    private static final String USER = "root";
    private static final String PASSWORD = "root";
    private static final String FIND_BY_ORIGIN_NAME_SQL = """
            SELECT
                t.step,
                t.transaction_type,
                t.amount,
                t.is_fraud,
                t.is_flagged_fraud,
                origin_customer.name AS origin_name,
                origin_customer.old_balance AS origin_old_balance,
                origin_customer.new_balance AS origin_new_balance,
                recipient_customer.name AS recipient_name,
                recipient_customer.old_balance AS recipient_old_balance,
                recipient_customer.new_balance AS recipient_new_balance
            FROM transactions t
            INNER JOIN transaction_customers origin_customer
                ON origin_customer.id = t.origin_customer_id
            INNER JOIN transaction_customers recipient_customer
                ON recipient_customer.id = t.recipient_customer_id
            WHERE origin_customer.name = ?
            ORDER BY t.step DESC
            LIMIT 1
            """;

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
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            try {
                int originCustomerId = saveOrGetCustomerId(conn, transaction.origin());
                int recipientCustomerId = saveOrGetCustomerId(conn, transaction.recipient());

                saveTransaction(conn, transaction, originCustomerId, recipientCustomerId);

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw new RuntimeException("Erro ao salvar transação e clientes", e);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Erro ao salvar transação", e);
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

    private int saveOrGetCustomerId(Connection conn, TransactionCustomer customer) throws SQLException {
        String sql = """
                INSERT INTO transaction_customers (name, old_balance, new_balance)
                VALUES (?, ?, ?)
                ON CONFLICT (name) DO UPDATE SET
                    old_balance = EXCLUDED.old_balance,
                    new_balance = EXCLUDED.new_balance
                RETURNING id
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, customer.name());
            stmt.setBigDecimal(2, customer.oldBalance());
            stmt.setBigDecimal(3, customer.newBalance());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }

        throw new RuntimeException("Erro ao obter ID do cliente");
    }

    private void saveTransaction(Connection conn, Transaction transaction, int originCustomerId, int recipientCustomerId) throws SQLException {
        String sql = """
                INSERT INTO transactions (
                    step,
                    transaction_type,
                    amount,
                    origin_customer_id,
                    recipient_customer_id,
                    is_fraud,
                    is_flagged_fraud
                ) VALUES (?, ?::transaction_type_enum, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, transaction.step());
            stmt.setString(2, transaction.type().name());
            stmt.setBigDecimal(3, transaction.amount());
            stmt.setInt(4, originCustomerId);
            stmt.setInt(5, recipientCustomerId);
            stmt.setBoolean(6, transaction.isFraud());
            stmt.setBoolean(7, transaction.isFlaggedFraud());

            stmt.executeUpdate();
        }
    }
}
