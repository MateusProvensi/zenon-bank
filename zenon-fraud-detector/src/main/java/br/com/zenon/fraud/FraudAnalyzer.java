package br.com.zenon.fraud;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public class FraudAnalyzer {
    private final List<Transaction> transactionsWithFraud;

    public FraudAnalyzer(List<Transaction> transactions) {
        this.transactionsWithFraud = transactions.stream().filter(Transaction::isFraud).toList();
    }

    public List<Transaction> getTransactionsWithFraud() {
        return transactionsWithFraud;
    }

    public List<Transaction> top3FraudBiggerValues() {
        return transactionsWithFraud.stream()
                .sorted((t1, t2) -> t2.amount().compareTo(t1.amount()))
                .limit(3)
                .toList();
    }

    public Set<String> getFiveSuspectsClientsWithBiggerAmounts() {
        return transactionsWithFraud.stream()
                .sorted((t1, t2) -> t2.amount().compareTo(t1.amount()))
                .map(transaction -> transaction.origin().name())
                .distinct()
                .limit(5)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public BigDecimal totalLoss() {
        return transactionsWithFraud.stream()
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<TransactionType, Long> fraudByType() {
        return transactionsWithFraud.stream()
                .collect(Collectors.groupingBy(Transaction::type, Collectors.counting()));
    }
}
