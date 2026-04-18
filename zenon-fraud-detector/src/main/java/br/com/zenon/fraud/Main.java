package br.com.zenon.fraud;

import java.util.List;

public class Main {

    static void main(String[] args) {
        TransactionIngestor transactionIngestor = new TransactionIngestor("data/paysim_with_bad_data.csv");
        //TransactionIngestor transactionIngestor = new TransactionIngestor("data/fraud_log.csv");

        List<Transaction> firstThousandsTransactions = transactionIngestor.getTransactionsLimitBy(1000);

        IO.println(firstThousandsTransactions.size());

         firstThousandsTransactions.forEach(System.out::println);
    }
}
