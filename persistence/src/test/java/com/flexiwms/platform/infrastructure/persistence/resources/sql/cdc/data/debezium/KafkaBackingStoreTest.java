package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaBackingStoreTest {

    @Test
    void getKafkaBackingStoreProperties_setsExpectedKeys() {
        KafkaBackingStore ks = new KafkaBackingStore(
                "topic1",
                "localhost:9092",
                "SSL",
                "/trust",
                "tp",
                "/key",
                "kp",
                "keypass",
                "app1",
                "3",
                "1");
        Properties p = ks.getKafkaBackingStoreProperties();
        assertEquals("org.apache.kafka.connect.storage.KafkaOffsetBackingStore", p.getProperty("offset.storage"));
        assertEquals("topic1.offset", p.getProperty("offset.storage.topic"));
        assertEquals("localhost:9092", p.getProperty("bootstrap.servers"));
        assertEquals("app1", p.getProperty("app.identifier"));
        assertTrue(p.getProperty("schema.history.internal.kafka.topic").contains("topic1"));
    }
}
