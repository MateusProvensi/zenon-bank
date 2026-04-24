package br.com.zenon.fraud;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository {

    Optional<Transaction> findByOriginName(String name);

    void save(Transaction transaction);

    default void saveBatch(List<Transaction> transactions) {
        for (Transaction transaction : transactions) {
            save(transaction);
        }
    }
}

