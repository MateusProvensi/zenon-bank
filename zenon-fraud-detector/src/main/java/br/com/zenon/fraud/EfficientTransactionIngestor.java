package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class EfficientTransactionIngestor {

    private static final String CSV_HEADER = "step,type,amount,nameOrig,oldbalanceOrg,newbalanceOrig,nameDest,oldbalanceDest,newbalanceDest,isFraud,isFlaggedFraud";
    public static final int LINE_BATCH_SIZE = 2_500;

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

    private final Semaphore dbPermits = new Semaphore(50);

    public EfficientTransactionIngestor(String pathFile) {
        this.pathFile = pathFile;
    }

    public void getTransactionsLimitBy(Integer maxTransactions, Consumer<Transaction> consumer) {
        try (Stream<String> lines = Files.lines(Path.of(this.pathFile))) {
            lines.skip(1)
                    .limit(maxTransactions)
                    .map(this::parseTransaction)
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .forEach(consumer);

        } catch (IOException e) {
            throw new IllegalStateException(MessageResolver.getMessage("error.file.read", pathFile), e);
        }
    }

    public void readAsBatch(Integer maxTransactions, Consumer<List<Transaction>> batchConsumer) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
             Stream<String> lines = Files.lines(Path.of(this.pathFile)).skip(1)) {
            Long counter = 1L;
            var iterator = lines.iterator();

            List<String> lineBatch = new ArrayList<>(LINE_BATCH_SIZE);

            while (iterator.hasNext()) {
                if (counter % 100_000 == 0) {
                    System.out.println("Processando linha de número (Casa das centenas de milhares): " + counter);
                }

                if (counter % 1_000_000 == 0) {
                    System.out.println("Processando linha de número (Casa dos Milhões): " + counter);
                }

                String line = iterator.next();

                lineBatch.add(line);

                if (lineBatch.size() >= LINE_BATCH_SIZE) {
                    final List<String> currentLinesBatch = List.copyOf(lineBatch);

                    executor.submit(() -> {
                        try {
                            executeBatch(currentLinesBatch, batchConsumer);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });

                    lineBatch.clear();
                }

                counter++;
            }

            if (!lineBatch.isEmpty()) {
                final List<String> currentLinesBatch = List.copyOf(lineBatch);

                executor.submit(() -> {
                    try {
                        executeBatch(currentLinesBatch, batchConsumer);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        } catch (IOException e) {
            throw new IllegalStateException(MessageResolver.getMessage("error.file.read", pathFile), e);
        }
    }

    private void executeBatch(List<String> lineBatch, Consumer<List<Transaction>> batchConsumer) {
        List<Transaction> transactions = lineBatch.stream()
                .map(this::parseTransaction)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();

        try {
            dbPermits.acquire();

            try {
                batchConsumer.accept(transactions);
            } finally {
                dbPermits.release();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Thread.currentThread().interrupt();
        }

    }

    private Optional<Transaction> parseTransaction(String line) {
        try {
            if (line.isBlank()) {
                return Optional.empty();
            }

            String[] colunas = line.split(",", -1);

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

            return Optional.of(new Transaction(
                    step,
                    type,
                    amount,
                    origin,
                    recipient,
                    isFraud,
                    isFlaggedFraud
            ));
        } catch (Exception e) {
            System.err.println(MessageResolver.getMessage("error.processing.transaction", line + " - " + e.getMessage()));
            return Optional.empty();
        }
    }

    private void validateColumnCount(String[] colunas) {
        if (colunas.length != CsvColumn.values().length) {
            throw new IllegalArgumentException(
                MessageResolver.getMessage("error.column.count",
                    CsvColumn.values().length,
                    colunas.length)
            );
        }
    }

    private void validateColumnsNotBlank(String[] colunas) {
        for (CsvColumn col : CsvColumn.values()) {
            String value = colunas[col.index];

            if (Objects.isNull(value) || value.isBlank()) {
                throw new IllegalArgumentException(
                    MessageResolver.getMessage("error.column.empty",
                        col.fieldName,
                        col.index)
                );
            }
        }
    }

    private Long parsePositiveLong(String value, String fieldName) {
        try {
            Long result = Long.parseLong(value.trim());

            if (result < 1) {
                throw new IllegalArgumentException(
                    MessageResolver.getMessage("error.field.positive", fieldName, result)
                );
            }

            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                MessageResolver.getMessage("error.field.valid.long", fieldName, value), e
            );
        }
    }

    private BigDecimal parseNonNegativeBigDecimal(String value, String fieldName) {
        try {
            BigDecimal result = new BigDecimal(value.trim());

            if (result.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                    MessageResolver.getMessage("error.field.non.negative", fieldName, result)
                );
            }

            return result;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                MessageResolver.getMessage("error.field.valid.decimal", fieldName, value), e
            );
        }
    }

    private String parseNonBlankString(String value, String fieldName) {
        String trimmed = value.trim();

        if (trimmed.isBlank()) {
            throw new IllegalArgumentException(
                MessageResolver.getMessage("error.field.not.empty", fieldName)
            );
        }

        return trimmed;
    }

    private TransactionType parseTransactionType(String value, String fieldName) {
        try {
            return TransactionType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                MessageResolver.getMessage("error.column.invalid.value", fieldName, value), e
            );
        }
    }

    private boolean parseBooleanFlag(String value, String fieldName) {
        return switch (value.trim()) {
            case "0" -> false;
            case "1" -> true;
            default -> throw new IllegalArgumentException(
                MessageResolver.getMessage("error.field.boolean.flag", fieldName, value)
            );
        };
    }

}
