package br.com.zenon.fraud;

import java.util.List;

public class DBMain {

    void main() {
        TransactionIngestor transactionIngestor = new TransactionIngestor("data/fraud_log.csv");

        List<Transaction> transactions = transactionIngestor.getTransactionsLimitBy(10_000);

        TransactionRepository transactionRepository = new TransactionSQLRepository();

//        transactions.forEach(transactionRepository::save);

        transactionRepository.findByOriginName("C1231006815").ifPresentOrElse(
                transaction -> System.out.println("Transaction found: " + transaction),
                () -> System.out.println("Transaction not found")
        );

        transactionRepository.findByOriginName("C12345").ifPresentOrElse(
                transaction -> System.out.println("Transaction found: " + transaction),
                () -> System.out.println("Transaction not found")
        );
    }

}
