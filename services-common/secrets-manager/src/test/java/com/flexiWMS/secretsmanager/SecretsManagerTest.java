package com.flexiWMS.secretsmanager;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecretsManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void fetchSecrets_readsSecretsFromNestedFiles() throws IOException {
        Path nestedDir = Files.createDirectories(tempDir.resolve("db/credentials"));
        Files.writeString(nestedDir.resolve("username.txt"), "alice");
        Files.writeString(tempDir.resolve("token"), "abc123");

        var settings = new SecretsManagerSettings.SecretsManagerFileSettings(tempDir.toString());

        Properties properties = SecretsManager.fetchSecrets(settings);

        assertEquals("alice", properties.getProperty("db.credentials.username"));
        assertEquals("abc123", properties.getProperty("token"));
    }

    @Test
    void fetchSecrets_readsMultiSecretsFile() throws IOException {
        Files.writeString(
                tempDir.resolve("secrets.txt"),
                "db/username=alice\napi/key=xyz\n"
        );

        var settings = new SecretsManagerSettings.MultiSecretsManagerFileSettings(
                tempDir.toString(),
                "secrets.txt"
        );

        Properties properties = SecretsManager.fetchSecrets(settings);

        assertEquals("alice", properties.getProperty("db.username"));
        assertEquals("xyz", properties.getProperty("api.key"));
    }

    @Test
    void fetchSecrets_throwsWhenRootPathMissing() {
        var settings = new SecretsManagerSettings.SecretsManagerFileSettings(
                tempDir.resolve("does-not-exist").toString()
        );

        assertThrows(NonTransientException.class, () -> SecretsManager.fetchSecrets(settings));
    }
}
