package br.com.zenon.fraud;

import java.util.List;

public class Main {

    static void main(String[] args) {
        //TransactionIngestor transactionIngestor = new TransactionIngestor("data/paysim_with_bad_data.csv");
        TransactionIngestor transactionIngestor = new TransactionIngestor("data/fraud_log.csv");

        List<Transaction> firstFiftyThousandsTransactions = transactionIngestor.getTransactionsLimitBy(50_000);

        FraudAnalyzer fraudAnalyzer = new FraudAnalyzer(firstFiftyThousandsTransactions);

        System.out.println("1. Total transactions with Fraud: " + fraudAnalyzer.getTransactionsWithFraud().size());
        System.out.println("2. Top 3 transactions with bigger values: ");
        fraudAnalyzer.top3FraudBiggerValues().forEach((transaction -> System.out.println(transaction.amount())));
        System.out.println("3. Suspect Clients: ");
        fraudAnalyzer.getFiveSuspectsClientsWithBiggerAmounts().forEach(System.out::println);
        System.out.println("4. Total Loss: ");
        System.out.println(fraudAnalyzer.totalLoss());
        System.out.println("5. Fraud BY Type Transacion: ");
        fraudAnalyzer.fraudByType().forEach((type, amount) -> System.out.println(type + ": " + amount));
    }
}
