package com.flexiWMS.secretsmanager;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecretsManagerSettingsTest {

    @Test
    void fileSettings_exposesRootPathAndSource() {
        var settings = new SecretsManagerSettings.SecretsManagerFileSettings("/tmp/secrets");

        assertEquals("/tmp/secrets", settings.getRootPath());
        assertEquals(SecretsSource.FILES, settings.getSecretsSource());
    }

    @Test
    void multiFileSettings_exposesValuesAndSource() {
        var settings = new SecretsManagerSettings.MultiSecretsManagerFileSettings("/tmp/secrets", "all.txt");

        assertEquals("/tmp/secrets", settings.getRootPath());
        assertEquals("all.txt", settings.getMultiSecretFileName());
        assertEquals(SecretsSource.MULTI_FILE, settings.getSecretsSource());
    }
}
