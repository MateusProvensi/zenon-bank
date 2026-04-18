package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TransactionIngestor {

    private static final String CSV_HEADER = "step,type,amount,nameOrig,oldbalanceOrg,newbalanceOrig,nameDest,oldbalanceDest,newbalanceDest,isFraud,isFlaggedFraud";

    private enum CsvColumn {
        STEP(0, "step"),
        TYPE(1, "type"),
        AMOUNT(2, "amount"),
        NAME_ORIGIN(3, "nameOrig"),
        OLD_BALANCE_ORIGIN(4, "oldbalanceOrg"),
        NEW_BALANCE_ORIGIN(5, "newbalanceOrig"),
        NAME_RECIPIENT(6, "nameDest"),
        OLD_BALANCE_RECIPIENT(7, "oldbalanceDest"),
        NEW_BALANCE_RECIPIENT(8, "newbalanceDest"),
        IS_FRAUD(9, "isFraud"),
        IS_FLAGGED_FRAUD(10, "isFlaggedFraud");

        final int index;
        final String fieldName;

        CsvColumn(int index, String fieldName) {
            this.index = index;
            this.fieldName = fieldName;
        }
    }

    private final String pathFile;

    public TransactionIngestor(String pathFile) {
        this.pathFile = pathFile;
    }

    public List<Transaction> getTransactionsLimitBy(Integer maxTransactions) {
        try (BufferedReader br = new BufferedReader(new FileReader(pathFile))) {
            String header = br.readLine();

            if (header == null) {
                return List.of();
            }

            if (!CSV_HEADER.equals(header.trim())) {
                throw new IllegalStateException("CSV Header incorrect: " + header);
            }

            List<Transaction> transactions = new ArrayList<>();

            String line;

            while ((line = br.readLine()) != null && (maxTransactions == 0 || transactions.size() < maxTransactions)) {
                if (line.isBlank()) {
                    continue;
                }

                Transaction transaction = parseTransaction(line);

                if (Objects.isNull(transaction)) {
                    continue;
                }

                transactions.add(transaction);
            }

            return List.copyOf(transactions);

        } catch (IOException e) {
            throw new IllegalStateException("Error reading transactions file: " + pathFile, e);
        }

    }

    private Transaction parseTransaction(String linha) {
        try {
            String[] colunas = linha.split(",", -1);

            validateColumnCount(colunas);
            validateColumnsNotBlank(colunas);

            Long step = parsePositiveLong(colunas[CsvColumn.STEP.index], CsvColumn.STEP.fieldName);
            TransactionType type = parseTransactionType(colunas[CsvColumn.TYPE.index], CsvColumn.TYPE.fieldName);
            BigDecimal amount = parseNonNegativeBigDecimal(colunas[CsvColumn.AMOUNT.index], CsvColumn.AMOUNT.fieldName);

            BigDecimal oldBalanceOrigin = parseNonNegativeBigDecimal(colunas[CsvColumn.OLD_BALANCE_ORIGIN.index], CsvColumn.OLD_BALANCE_ORIGIN.fieldName);
            BigDecimal newBalanceOrigin = parseNonNegativeBigDecimal(colunas[CsvColumn.NEW_BALANCE_ORIGIN.index], CsvColumn.NEW_BALANCE_ORIGIN.fieldName);
            String nameOrigin = parseNonBlankString(colunas[CsvColumn.NAME_ORIGIN.index], CsvColumn.NAME_ORIGIN.fieldName);

            BigDecimal oldBalanceRecipient = parseNonNegativeBigDecimal(colunas[CsvColumn.OLD_BALANCE_RECIPIENT.index], CsvColumn.OLD_BALANCE_RECIPIENT.fieldName);
            BigDecimal newBalanceRecipient = parseNonNegativeBigDecimal(colunas[CsvColumn.NEW_BALANCE_RECIPIENT.index], CsvColumn.NEW_BALANCE_RECIPIENT.fieldName);
            String nameRecipient = parseNonBlankString(colunas[CsvColumn.NAME_RECIPIENT.index], CsvColumn.NAME_RECIPIENT.fieldName);

            boolean isFraud = parseBooleanFlag(colunas[CsvColumn.IS_FRAUD.index], CsvColumn.IS_FRAUD.fieldName);
            boolean isFlaggedFraud = parseBooleanFlag(colunas[CsvColumn.IS_FLAGGED_FRAUD.index], CsvColumn.IS_FLAGGED_FRAUD.fieldName);

            TransactionCustomer origin = new TransactionCustomer(nameOrigin, oldBalanceOrigin, newBalanceOrigin);
            TransactionCustomer recipient = new TransactionCustomer(nameRecipient, oldBalanceRecipient, newBalanceRecipient);

            return new Transaction(
                    step,
                    type,
                    amount,
                    origin,
                    recipient,
                    isFraud,
                    isFlaggedFraud
            );
        } catch (Exception e) {
            System.err.println("Error: " + linha + " - " + e.getMessage());
            return null;
        }
    }

    private void validateColumnCount(String[] colunas) {
        if (colunas.length != CsvColumn.values().length) {
            throw new IllegalArgumentException("Expected " + CsvColumn.values().length + " columns, but found " + colunas.length);
        }
    }

    private void validateColumnsNotBlank(String[] colunas) {
        for (CsvColumn col : CsvColumn.values()) {
            String value = colunas[col.index];

            if (Objects.isNull(value) || value.isBlank()) {
                throw new IllegalArgumentException("Field '" + col.fieldName + "' (column " + col.index + ") should not be empty");
            }
        }
    }

    private Long parsePositiveLong(String value, String fieldName) {
        try {
            Long result = Long.parseLong(value.trim());

            if (result < 1) {
                throw new IllegalArgumentException("Field '" + fieldName + "' should be positive, got: " + result);
            }

            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Field '" + fieldName + "' should be a valid long number, got: " + value, e);
        }
    }

    private BigDecimal parseNonNegativeBigDecimal(String value, String fieldName) {
        try {
            BigDecimal result = new BigDecimal(value.trim());

            if (result.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Field '" + fieldName + "' should be non-negative, got: " + result);
            }

            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Field '" + fieldName + "' should be a valid decimal number, got: " + value, e);
        }
    }

    private String parseNonBlankString(String value, String fieldName) {
        String trimmed = value.trim();

        if (trimmed.isBlank()) {
            throw new IllegalArgumentException("Field '" + fieldName + "' should not be empty");
        }

        return trimmed;
    }

    private TransactionType parseTransactionType(String value, String fieldName) {
        try {
            return TransactionType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Field '" + fieldName + "' has invalid value: " + value, e);
        }
    }

    private boolean parseBooleanFlag(String value, String fieldName) {
        return switch (value.trim()) {
            case "0" -> false;
            case "1" -> true;
            default -> throw new IllegalArgumentException("Field '" + fieldName + "' should be 0 or 1, got: " + value);
        };
    }

}
