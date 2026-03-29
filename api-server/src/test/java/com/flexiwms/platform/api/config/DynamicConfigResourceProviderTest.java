package com.flexiwms.platform.api.config;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DynamicConfigResourceProviderTest {

    @Test
    void open_returnsConfigBytesRegardlessOfPath() throws Exception {
        String yaml = "version: \"9.9.9\"\n";
        DynamicConfigResourceProvider provider = new DynamicConfigResourceProvider(yaml);
        String read;
        try (var in = provider.open("ignored-path")) {
            read = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines()
                    .collect(Collectors.joining("\n"));
        }
        assertEquals(yaml.trim(), read.trim());
    }
}
