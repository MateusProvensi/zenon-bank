package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

public class Main {

    void main(String[] args) {
        TransactionReport transactionReport = new TransactionReport("data/fraud_log.csv");

        //List<Transaction> transactions = transactionIngestor.getTransactionsLimitBy(100_000);

        Stream<String> lines = transactionReport.getStreamsFile();

        Long totalLines = -1L;
        Long totalFraud = 0L;
        BigDecimal totalAmount = BigDecimal.ZERO;


        for (String line : (Iterable<String>) lines::iterator) {
            try {
                totalLines++;

                if (totalLines.equals(0L)) {
                    continue;
                }

                String[] fields = line.split(",");

                BigDecimal amount = new BigDecimal(fields[2].trim());

                boolean isFraud = fields[9].trim().equals("1");

                if (isFraud) {
                    totalFraud++;
                }

                totalAmount = totalAmount.add(amount);
            } catch (Exception e) {
                System.err.println("Error processing transactions: " + e.getMessage());
                System.err.println("Line content: " + line);
            }
        }

        System.out.println("Total lines: " + totalLines);
        System.out.println("Total fraud transactions: " + totalFraud);
        System.out.println("Total amount: " + totalAmount);


    }
}
