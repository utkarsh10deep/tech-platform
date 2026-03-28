package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ProducerConsumerKafkaRecordTest {

    @Test
    void producerRecordSetsAndReadsHeaders() {
        ProducerKafkaRecord<String, String> rec = new ProducerKafkaRecord<>("t", "k", "v");
        rec.setHeader("h1", "x");
        Map<String, Object> headers = rec.getHeaders();
        assertEquals("x", headers.get("h1"));
    }

    @Test
    void consumerRecordExposesHeadersAndBlocksSetHeader() {
        Headers headers = new RecordHeaders(new RecordHeader[]{new RecordHeader("hk", "hv".getBytes())});
        ConsumerRecord<byte[], byte[]> raw = new ConsumerRecord<>(
                "topic", 0, 1L,
                System.currentTimeMillis(),
                TimestampType.CREATE_TIME,
                0, 0,
                "k".getBytes(), "v".getBytes(),
                headers,
                Optional.empty()
        );
        ConsumerKafkaRecord ckr = new ConsumerKafkaRecord(raw);
        assertSame(raw, ckr.getRecord());
        assertEquals("hv", ckr.getHeaders().get("hk"));
        assertThrows(org.apache.commons.lang3.NotImplementedException.class, () -> ckr.setHeader("a", "b"));
    }
}
