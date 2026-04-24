package br.com.zenon.fraud;

public class IngestionMain {

    void main() {
        EfficientTransactionIngestor transactionIngestor = new EfficientTransactionIngestor("data/fraud_log.csv");

        TransactionRepository transactionRepository = new TransactionSQLRepository();

        long startMillis = System.currentTimeMillis();
        System.out.println("Ingestao iniciada em (ms): " + startMillis);

        try {
            transactionIngestor.readAsBatch(10_000, transactionRepository::saveBatch);
        } finally {
            long endMillis = System.currentTimeMillis();
            long durationMillis = endMillis - startMillis;

            // 6.362.620

            System.out.println("Ingestao finalizada em (ms): " + endMillis);
            System.out.println("Tempo total (ms): " + durationMillis);
            System.out.println("Tempo total (s): " + (durationMillis / 1000.0));
        }
    }

}
