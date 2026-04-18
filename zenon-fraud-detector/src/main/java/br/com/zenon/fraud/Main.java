package br.com.zenon.fraud;

import java.util.List;

public class Main {

    void main(String[] args) {
        TransactionIngestor transactionIngestor = new TransactionIngestor("data/fraud_log.csv");

        List<Transaction> transactions = transactionIngestor.getTransactionsLimitBy(100_000);

        TransactionRepository transactionListRepository = new TransactionListRepository(transactions);

        TransactionRepository transactionMapRepository = new TransactionMapRepository(transactions);

//        String originNameNotExists = "C12345";
//
//        transactionListRepository.findByOriginName(originNameNotExists).ifPresentOrElse(
//                transaction -> System.out.println("Transaction found: " + transaction),
//                () -> System.out.println("Transaction not found for origin name: " + originNameNotExists)
//        );
//
//        String originNameExists = "C1231006815";
//
//        transactionListRepository.findByOriginName(originNameExists).ifPresentOrElse(
//                transaction -> System.out.println("Transaction found: " + transaction),
//                () -> System.out.println("Transaction not found for origin name: " + originNameExists)
//        );

        long initialTime = System.nanoTime();

        String lastOriginName = "C1868032458";

        transactionListRepository.findByOriginName(lastOriginName).ifPresentOrElse(
                transaction -> System.out.println("Transaction found: " + transaction),
                () -> System.out.println("Transaction not found for origin name: " + lastOriginName)
        );

        long finalTime = System.nanoTime();

        long durationTime = finalTime - initialTime;

        System.out.println("Duration time: " + durationTime + " nanoseconds");

        initialTime = System.nanoTime();

        transactionListRepository.findByOriginName(lastOriginName).ifPresentOrElse(
                transaction -> System.out.println("Transaction found: " + transaction),
                () -> System.out.println("Transaction not found for origin name: " + lastOriginName)
        );

        finalTime = System.nanoTime();

        durationTime = finalTime - initialTime;

        System.out.println("Duration time: " + durationTime + " nanoseconds");


    }
}
