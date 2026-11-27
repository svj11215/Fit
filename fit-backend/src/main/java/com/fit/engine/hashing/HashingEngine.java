package com.fit.engine.hashing;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class HashingEngine {

    private static final String ALGORITHM = "SHA-256";
    private static final int BUFFER_SIZE = 8192;

    private HashingEngine() {
        // Utility class
    }

    /**
     * Generates SHA-256 hash for byte content.
     */
    public static String hash(byte[] content) {
        if (content == null) {
            throw new IllegalArgumentException("Content cannot be null");
        }

        MessageDigest digest = createDigest();
        byte[] hashBytes = digest.digest(content);

        return HexFormat.of().formatHex(hashBytes);
    }

    /**
     * Generates SHA-256 hash for a file.
     * Reads the file in chunks to support large files.
     */
    public static String hash(Path filePath) throws IOException {
        if (filePath == null || !Files.isRegularFile(filePath)
                || !Files.isReadable(filePath)) {
            throw new IllegalArgumentException(
                    "Invalid or unreadable file: " + filePath);
        }

        MessageDigest digest = createDigest();

        try (InputStream input = Files.newInputStream(filePath)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;

            while ((bytesRead = input.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }

        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Creates a new SHA-256 MessageDigest instance.
     */
    private static MessageDigest createDigest() {
        try {
            return MessageDigest.getInstance(ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable", e);
        }
    }
}
