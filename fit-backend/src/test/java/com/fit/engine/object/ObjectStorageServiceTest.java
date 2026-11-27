package com.fit.engine.object;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ObjectStorageServiceTest {

    @TempDir
    Path tempDir;

    private ObjectStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new ObjectStorageService(tempDir.toString());
    }

    @Test
    void shouldStoreAndRetrieveContent() throws IOException {

        byte[] content = "Hello FIT".getBytes(StandardCharsets.UTF_8);

        String hash = storage.store(content);

        assertTrue(storage.exists(hash));
        assertArrayEquals(content, storage.retrieve(hash));
    }

    @Test
    void identicalContentShouldNotCreateDuplicateObjects()
            throws IOException {

        byte[] content = "FIT Version Control".getBytes(
                StandardCharsets.UTF_8);

        String firstHash = storage.store(content);
        String secondHash = storage.store(content);

        assertEquals(firstHash, secondHash);
        assertTrue(storage.exists(firstHash));
    }

    @Test
    void shouldStoreFileDirectly() throws IOException {

        Path source = tempDir.resolve("Main.java");

        Files.writeString(source, "public class Main {}");

        String hash = storage.store(source);

        assertTrue(storage.exists(hash));

        assertArrayEquals(
                Files.readAllBytes(source),
                storage.retrieve(hash)
        );
    }

    @Test
    void shouldReturnFalseForNonExistingObject() {

        String unknownHash = "a".repeat(64);

        assertFalse(storage.exists(unknownHash));
    }

    @Test
    void shouldRejectInvalidObjectIdentifier() {

        assertThrows(
                IllegalArgumentException.class,
                () -> storage.retrieve("invalid-hash")
        );
    }

    @Test
    void shouldFailWhenObjectDoesNotExist() {

        String unknownHash = "b".repeat(64);

        assertThrows(
                IOException.class,
                () -> storage.retrieve(unknownHash)
        );
    }

    @Test
    void shouldStoreEmptyContent() throws IOException {

        byte[] content = new byte[0];

        String hash = storage.store(content);

        assertTrue(storage.exists(hash));
        assertArrayEquals(content, storage.retrieve(hash));
    }
}
