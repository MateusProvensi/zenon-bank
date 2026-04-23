package br.com.zenon.fraud;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TransactionMapRepository implements TransactionRepository {

    private final Map<String, Transaction> transactionsByOriginName;

    public TransactionMapRepository(List<Transaction> transactions) {
        Map<String, Transaction> index = new LinkedHashMap<>();

        for (Transaction transaction : transactions) {
            index.putIfAbsent(transaction.origin().name(), transaction);
        }

        this.transactionsByOriginName = Map.copyOf(index);
    }

    @Override
    public Optional<Transaction> findByOriginName(String name) {
        return Optional.ofNullable(transactionsByOriginName.get(name));
    }

    @Override
    public void save(Transaction transaction) {
        transactionsByOriginName.putIfAbsent(transaction.origin().name(), transaction);
    }
}

