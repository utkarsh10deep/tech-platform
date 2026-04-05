package com.flexiWMS.services.common.scm;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SCMTest {

    @TempDir
    Path tempDir;

    @Test
    void loadPropertiesFile_readsProperties() throws IOException {
        Path file = tempDir.resolve("app.properties");
        Files.writeString(file, "alpha=1\nbeta=two\n");

        Properties properties = SCM.loadPropertiesFile(file.toString());

        assertEquals("1", properties.getProperty("alpha"));
        assertEquals("two", properties.getProperty("beta"));
    }

    @Test
    void loadJsonFile_parsesScalarAndArrayTypes() throws IOException {
        Path file = tempDir.resolve("app.json");
        Files.writeString(
                file,
                "{\n" +
                        "  \"configResolution\": {\n" +
                        "    \"resolved\": {\n" +
                        "      \"enabled\": true,\n" +
                        "      \"port\": 8080,\n" +
                        "      \"name\": \"svc\",\n" +
                        "      \"tags\": [\"a\", \"b\"],\n" +
                        "      \"weights\": [1, 2]\n" +
                        "    }\n" +
                        "  }\n" +
                        "}\n"
        );

        Properties properties = SCM.loadJsonFile(file.toString());

        assertEquals(true, properties.get("enabled"));
        assertEquals(8080, properties.get("port"));
        assertEquals("svc", properties.get("name"));
        assertInstanceOf(List.class, properties.get("tags"));
        assertEquals(List.of("a", "b"), properties.get("tags"));
        assertEquals(List.of(1, 2), properties.get("weights"));
    }

    @Test
    void loadConfigs_andLoadConfigsForSpecifiedNode_applyExpectedScoping() throws IOException {
        Files.writeString(tempDir.resolve("env.properties"), "timeout=30\n");
        Files.writeString(tempDir.resolve("site.properties"), "region=us\n");
        Files.writeString(tempDir.resolve("service.properties"), "name=orders\n");

        var settings = new SCMSettings(tempDir.toString(), List.of("env", "site", "service"));

        Properties allTree = SCM.loadConfigs(settings);
        Properties finalNodeOnly = SCM.loadConfigsForSpecifiedNode(settings);

        assertEquals("30", allTree.getProperty("env.timeout"));
        assertEquals("us", allTree.getProperty("env.site.region"));
        assertEquals("orders", allTree.getProperty("env.site.service.name"));

        assertEquals("orders", finalNodeOnly.getProperty("env.site.service.name"));
        assertEquals(1, finalNodeOnly.size());
    }

    @Test
    void loadConfigs_throwsForInvalidDirectory() {
        var settings = new SCMSettings(tempDir.resolve("missing").toString(), List.of("env"));

        assertThrows(NonTransientException.class, () -> SCM.loadConfigs(settings));
    }
}
