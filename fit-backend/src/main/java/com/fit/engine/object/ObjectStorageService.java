package com.fit.engine.object;

import com.fit.engine.hashing.HashingEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

@Component
public class ObjectStorageService {

    private static final Pattern HASH_PATTERN =
            Pattern.compile("^[a-f0-9]{64}$");

    private final Path storageRoot;

    public ObjectStorageService(
            @Value("${fit.storage.root:./fit-storage}") String storageRoot) {

        this.storageRoot = Path.of(storageRoot)
                .toAbsolutePath()
                .normalize();
    }

    /**
     * Stores byte content and returns its SHA-256 object identifier.
     */
    public String store(byte[] content) throws IOException {

        if (content == null) {
            throw new IllegalArgumentException("Content cannot be null");
        }

        String hash = HashingEngine.hash(content);
        Path target = getObjectPath(hash);

        if (Files.exists(target)) {
            return hash;
        }

        Files.createDirectories(target.getParent());

        Path temporaryFile = Files.createTempFile(
                target.getParent(), ".fit-", ".tmp");

        try {
            Files.write(temporaryFile, content);
            moveIntoStorage(temporaryFile, target);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }

        return hash;
    }

    /**
     * Stores a file without loading its entire content into memory.
     */
    public String store(Path sourceFile) throws IOException {

        if (sourceFile == null ||
                !Files.isRegularFile(sourceFile) ||
                !Files.isReadable(sourceFile)) {
            throw new IllegalArgumentException(
                    "Invalid or unreadable source file");
        }

        String hash = HashingEngine.hash(sourceFile);
        Path target = getObjectPath(hash);

        if (Files.exists(target)) {
            return hash;
        }

        Files.createDirectories(target.getParent());

        Path temporaryFile = Files.createTempFile(
                target.getParent(), ".fit-", ".tmp");

        try {
            Files.copy(sourceFile, temporaryFile,
                    StandardCopyOption.REPLACE_EXISTING);

            moveIntoStorage(temporaryFile, target);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }

        return hash;
    }

    /**
     * Retrieves stored content using its object identifier.
     */
    public byte[] retrieve(String hash) throws IOException {

        Path objectPath = getObjectPath(hash);

        if (!Files.isRegularFile(objectPath)) {
            throw new IOException("Object not found: " + hash);
        }

        return Files.readAllBytes(objectPath);
    }

    /**
     * Checks whether an object exists.
     */
    public boolean exists(String hash) {

        return Files.isRegularFile(getObjectPath(hash));
    }

    /**
     * Resolves the physical storage location of an object.
     */
    public Path getObjectPath(String hash) {

        if (hash == null || !HASH_PATTERN.matcher(hash).matches()) {
            throw new IllegalArgumentException(
                    "Invalid SHA-256 object identifier");
        }

        return storageRoot
                .resolve(hash.substring(0, 2))
                .resolve(hash.substring(2))
                .normalize();
    }

    /**
     * Moves a completed temporary object into permanent storage.
     */
    private void moveIntoStorage(Path source, Path target)
            throws IOException {

        try {
            Files.move(source, target);
        } catch (FileAlreadyExistsException e) {
            // Identical object was already stored.
        }
    }
}
