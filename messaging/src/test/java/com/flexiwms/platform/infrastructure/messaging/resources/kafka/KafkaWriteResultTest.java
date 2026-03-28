package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KafkaWriteResultTest {

    @Test
    void mapsRecordMetadataToWriteResultMetadata() {
        RecordMetadata meta = mock(RecordMetadata.class);
        when(meta.topic()).thenReturn("orders");
        when(meta.partition()).thenReturn(3);
        when(meta.offset()).thenReturn(99L);

        KafkaWriteResult result = new KafkaWriteResult(meta);
        assertEquals(0, result.getData().length);
        assertEquals("orders", result.getMetadata().get("topic"));
        assertEquals(3, result.getMetadata().get("partition"));
        assertEquals(99L, result.getMetadata().get("offset"));
    }
}
