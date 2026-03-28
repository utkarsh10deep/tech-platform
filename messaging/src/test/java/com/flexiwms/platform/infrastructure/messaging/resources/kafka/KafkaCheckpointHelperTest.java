package com.flexiwms.platform.infrastructure.messaging.resources.kafka;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaCheckpointHelperTest {

    @Mock
    private Consumer<byte[], byte[]> consumer;

    private KafkaCheckpointHelper helper;

    @BeforeEach
    void setUp() {
        helper = new KafkaCheckpointHelper("orders", consumer);
    }

    @Test
    void constructorRejectsNullTopic() {
        assertThrows(NullPointerException.class, () -> new KafkaCheckpointHelper(null, consumer));
    }

    @Test
    void constructorRejectsNullConsumer() {
        assertThrows(NullPointerException.class, () -> new KafkaCheckpointHelper("t", null));
    }

    @Test
    void resetPreparesPartitions() {
        helper.reset(List.of(0, 1));
        assertNotNull(helper.getPartitionOffsets(0));
        assertNotNull(helper.getPartitionOffsets(1));
    }

    @Test
    void addAndCompleteMarksOffset() {
        helper.reset(List.of(0));
        helper.add(0, 10L);
        List<CheckpointOffset> offsets = helper.getPartitionOffsets(0);
        assertEquals(1, offsets.size());
        assertFalse(offsets.get(0).isCompleted());
        helper.complete(0, 10L);
        assertTrue(offsets.get(0).isCompleted());
    }

    @Test
    void checkpointCommitsCompletedOffsetsSync() {
        helper.reset(List.of(0));
        helper.add(0, 5L);
        helper.complete(0, 5L);
        for (int i = 0; i < 250; i++) {
            helper.checkpoint(false);
        }
        ArgumentCaptor<Map<TopicPartition, OffsetAndMetadata>> captor = ArgumentCaptor.forClass(Map.class);
        verify(consumer, atLeastOnce()).commitSync(captor.capture());
        TopicPartition tp = new TopicPartition("orders", 0);
        assertTrue(captor.getAllValues().stream().anyMatch(m -> m.containsKey(tp)));
    }
}
