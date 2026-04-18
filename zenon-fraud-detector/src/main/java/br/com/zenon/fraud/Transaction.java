package br.com.zenon.fraud;

import java.math.BigDecimal;

public record Transaction(
        Long step,
        TransactionType type,
        BigDecimal amount,
        String nameOrigin,
        BigDecimal oldBalanceOrigin,
        BigDecimal newBalanceOrigin,
        String nameDestiny,
        BigDecimal oldBalanceDestiny,
        BigDecimal newBalanceDestiny,
        boolean isFraud,
        boolean isFlaggedFraud
) {

}
