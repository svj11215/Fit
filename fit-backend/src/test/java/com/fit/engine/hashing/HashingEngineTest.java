package com.fit.engine.hashing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HashingEngineTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldGenerateCorrectSHA256Hash() {

        byte[] content = "hello".getBytes(StandardCharsets.UTF_8);

        String hash = HashingEngine.hash(content);

        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e"
          + "1b161e5c1fa7425e73043362938b9824",
            hash
        );
    }

    @Test
    void identicalContentShouldProduceSameHash() {

        byte[] first = "FIT Project".getBytes(StandardCharsets.UTF_8);
        byte[] second = "FIT Project".getBytes(StandardCharsets.UTF_8);

        assertEquals(
            HashingEngine.hash(first),
            HashingEngine.hash(second)
        );
    }

    @Test
    void differentContentShouldProduceDifferentHash() {

        byte[] first = "FIT".getBytes(StandardCharsets.UTF_8);
        byte[] second = "GIT".getBytes(StandardCharsets.UTF_8);

        assertNotEquals(
            HashingEngine.hash(first),
            HashingEngine.hash(second)
        );
    }

    @Test
    void shouldGenerateHashFromFile() throws IOException {

        Path file = tempDir.resolve("Main.java");

        Files.writeString(
            file,
            "public class Main {}",
            StandardCharsets.UTF_8
        );

        String fileHash = HashingEngine.hash(file);

        String expectedHash = HashingEngine.hash(
            "public class Main {}".getBytes(StandardCharsets.UTF_8)
        );

        assertEquals(expectedHash, fileHash);
    }

    @Test
    void shouldGenerateHashForEmptyContent() {

        String hash = HashingEngine.hash(new byte[0]);

        assertEquals(64, hash.length());
    }

    @Test
    void shouldRejectNullContent() {

        assertThrows(
            IllegalArgumentException.class,
            () -> HashingEngine.hash((byte[]) null)
        );
    }
}
