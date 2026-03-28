package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import com.flexiwms.platform.infrastructure.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class KafkaResourceParseTest {

    private Settings settings;

    @BeforeEach
    void bindSettings() {
        settings = Settings.getInstance();
        settings.setHostLookup(Optional::of);
    }

    @AfterEach
    void restoreHostLookup() {
        settings.setHostLookup(x -> Optional.empty());
    }

    @Test
    void schemeIsKafka() {
        assertEquals("kafka", new KafkaResource().getScheme());
    }

    @Test
    void parseBuildsDefinitionWithBrokerTopicAndDefaults() throws URISyntaxException {
        var def = (KafkaDefinition) new KafkaResource().parse("kafka://broker1:9092/orders?consumergroup=g1");
        assertEquals("broker1:9092", def.getBroker());
        assertEquals("orders", def.getTopic());
        assertEquals("g1", def.getConsumerGroup());
        assertEquals(500, def.getPollDelay());
        assertFalse(def.useStreams());
    }

    @Test
    void parseRejectsRewindWithStreams() {
        assertThrows(IllegalArgumentException.class,
                () -> new KafkaResource().parse(
                        "kafka://b:9092/t?usestreams=true&rewindoffsetbyminutes=5"));
    }

    @Test
    void parseRejectsEmptyBroker() {
        assertThrows(Exception.class, () -> new KafkaResource().parse("kafka:///topic"));
    }
}
