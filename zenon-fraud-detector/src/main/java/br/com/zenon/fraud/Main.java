package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.stream.Stream;

public class Main {

    void main(String[] args) {
        MessageResolver.setLocale("pt", "BR");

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
                String errorMsg = MessageResolver.getMessage("error.processing.transaction", e.getMessage());
                String lineMsg = MessageResolver.getMessage("error.line.content", line);

                System.err.println(errorMsg);
                System.err.println(lineMsg);
            }
        }

        System.out.println(MessageResolver.getMessage("report.total.lines", totalLines));
        System.out.println(MessageResolver.getMessage("report.total.fraud", totalFraud));
        System.out.println(MessageResolver.getMessage("report.total.amount", totalAmount));


    }
}
