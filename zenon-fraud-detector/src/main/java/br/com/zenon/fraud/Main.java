package br.com.zenon.fraud;

import java.util.List;

public class Main {

    static void main(String[] args) {
        TransactionIngestor transactionIngestor = new TransactionIngestor("data/fraud_log.csv");

        List<Transaction> firstThousandsTransactions = transactionIngestor.getFirstThousandsTransactions();

         firstThousandsTransactions.forEach(System.out::println);
    }
}
