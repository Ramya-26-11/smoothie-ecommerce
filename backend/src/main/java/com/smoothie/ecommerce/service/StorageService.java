package com.smoothie.ecommerce.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Default storage uses the local filesystem (free).
 * Set app.storage.type=azure in application.properties to switch to Azure Blob.
 */
@Service
@Slf4j
public class StorageService {

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDir;

    public String saveFile(String filename, byte[] content) throws IOException {
        Path dir = Paths.get(uploadDir);
        Files.createDirectories(dir);
        String timestamped = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + "_" + filename;
        Path target = dir.resolve(timestamped);
        Files.write(target, content);
        log.info("Saved file: {}", target.toAbsolutePath());
        return target.toString();
    }

    public byte[] readFile(String filePath) throws IOException {
        return Files.readAllBytes(Paths.get(filePath));
    }

    public void listUploads(java.util.function.Consumer<String> callback) throws IOException {
        Path dir = Paths.get(uploadDir);
        if (!Files.exists(dir)) return;
        Files.list(dir)
            .filter(p -> p.toString().endsWith(".csv"))
            .forEach(p -> callback.accept(p.toString()));
    }
}
