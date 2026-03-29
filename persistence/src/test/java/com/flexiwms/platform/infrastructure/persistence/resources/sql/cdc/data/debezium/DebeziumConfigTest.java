package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebeziumConfigTest {

    @Test
    void buildsPropertiesFromJdbcUrl() throws URISyntaxException {
        String jdbc = "jdbc:sqlserver://h:1433;database=db1;user=u;password=p";
        Map<String, String> extra = new HashMap<>();
        DebeziumConfig cfg = new DebeziumConfig(jdbc, "dbo.t", extra);
        var p = cfg.getProperties();
        assertEquals("db1", p.getProperty(DebeziumConfig.DEB_DATABASE_NAME_KEY));
        assertEquals("u", p.getProperty("database.user"));
        assertTrue(p.getProperty("name").contains("h"));
        assertDoesNotThrow(cfg::validate);
    }

    @Test
    void setKafkaAsBackingStore_mergesKafkaProperties() throws URISyntaxException {
        String jdbc = "jdbc:sqlserver://h:1433;database=db1;user=u;password=p";
        DebeziumConfig cfg = new DebeziumConfig(jdbc, "dbo.t", Map.of());
        KafkaBackingStore ks = new KafkaBackingStore(
                "t", "localhost:9092", "PLAINTEXT", "", "", "", "", "", "id", "1", "1");
        cfg.setKafkaAsBackingStore(ks);
        assertTrue(cfg.getProperties().getProperty("bootstrap.servers").contains("9092"));
    }
}
