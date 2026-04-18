package br.com.zenon.fraud;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public class TransactionReport {

    private final String filePath;

    public TransactionReport(String filePath) {
        this.filePath = filePath;
    }

    public Stream<String> getStreamsFile() {
        try {
            return Files.lines(Path.of(this.filePath));
        } catch (Exception e) {
            throw new RuntimeException("Error reading file: " + filePath, e);
        }
    }

}
