package br.com.zenon.fraud;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TransactionIngestor {

    private static final String CSV_HEADER = "step,type,amount,nameOrig,oldbalanceOrg,newbalanceOrig,nameDest,oldbalanceDest,newbalanceDest,isFraud,isFlaggedFraud";
    private static final int MAX_TRANSACTIONS = 1_000;

    private final String caminhoArquivo;

    public TransactionIngestor(String caminhoArquivo) {
        this.caminhoArquivo = caminhoArquivo;
    }

    public List<Transaction> getFirstThousandsTransactions() {
        try (BufferedReader br = new BufferedReader(new FileReader(caminhoArquivo))) {
            String cabecalho = br.readLine();

            if (cabecalho == null) {
                return List.of();
            }

            if (!CSV_HEADER.equals(cabecalho.trim())) {
                throw new IllegalStateException("Cabeçalho CSV inválido: " + cabecalho);
            }

            List<Transaction> transactions = new ArrayList<>();

            String linha;

            while ((linha = br.readLine()) != null && transactions.size() < MAX_TRANSACTIONS) {
                if (linha.isBlank()) {
                    continue;
                }

                transactions.add(parseTransaction(linha));
            }

            return List.copyOf(transactions);

        } catch (IOException e) {
            throw new IllegalStateException("Erro ao ler arquivo de transações: " + caminhoArquivo, e);
        }

    }

    private Transaction parseTransaction(String linha) {
        String[] colunas = linha.split(",", -1);

        return new Transaction(
                Long.parseLong(colunas[0].trim()),
                TransactionType.valueOf(colunas[1].trim()),
                new BigDecimal(colunas[2].trim()),
                colunas[3].trim(),
                new BigDecimal(colunas[4].trim()),
                new BigDecimal(colunas[5].trim()),
                colunas[6].trim(),
                new BigDecimal(colunas[7].trim()),
                new BigDecimal(colunas[8].trim()),
                parseBooleanFlag(colunas[9]),
                parseBooleanFlag(colunas[10])
        );
    }

    private boolean parseBooleanFlag(String value) {
        return switch (value.trim()) {
            case "0" -> false;
            case "1" -> true;
            default -> throw new IllegalArgumentException("Valor booleano inválido no CSV: " + value);
        };
    }

}
