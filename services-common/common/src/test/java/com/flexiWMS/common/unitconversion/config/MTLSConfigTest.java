package com.flexiwms.common.unitconversion.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MTLSConfigTest {

    @Test
    void toMutualTlsAuthentication_mapsAllConfiguredFields() throws Exception {
        String json = "{\n" +
                "  \"name\": \"external-api\",\n" +
                "  \"cipherSuite\": \"TLS_AES_128_GCM_SHA256\",\n" +
                "  \"pathToTrustStore\": \"/tmp/trust.jks\",\n" +
                "  \"trustStorePassword\": \"trust-pass\",\n" +
                "  \"pathToKeyStore\": \"/tmp/key.jks\",\n" +
                "  \"keyStorePassword\": \"key-pass\"\n" +
                "}";

        MTLSConfig config = new ObjectMapper().readValue(json, MTLSConfig.class);
        var auth = config.toMutualTlsAuthentication();

        assertEquals("/tmp/key.jks", auth.getKeyStorePath());
        assertEquals("key-pass", auth.getKeyStorePassword());
        assertEquals("TLS_AES_128_GCM_SHA256", auth.getCipherSuite().orElseThrow());
        assertTrue(config.getCipherSuite().isPresent());
    }
}
