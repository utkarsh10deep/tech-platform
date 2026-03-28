package com.flexiwms.platform.infrastructure.messaging.resources.kafka;


import com.flexiwms.platform.infrastructure.function.Action;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static com.google.common.base.Preconditions.checkNotNull;

class KafkaCheckpointHelper {

    private static final Logger log = LogManager.getLogger(KafkaCheckpointHelper.class);
    private static final int FORCE_CHECKPOINT_AFTER_COUNT = 250;

    private final AtomicBoolean lock = new AtomicBoolean(false);
    private final String topic;
    private final Consumer<byte[], byte[]> kafkaConsumer;
    private final Map<Integer, List<CheckpointOffset>> partitionOffsets;
    private final Map<TopicPartition, OffsetAndMetadata> maxCompletedOffsets = new HashMap<>();
    private final AtomicLong inactivityCount = new AtomicLong(0);

    KafkaCheckpointHelper(final String topic,
                          final Consumer<byte[], byte[]> kafkaConsumer) {

        checkNotNull(topic, "Topic must not be null");
        checkNotNull(kafkaConsumer, "kafkaConsumer must not be null");

        this.topic = topic;
        this.kafkaConsumer = kafkaConsumer;
        this.partitionOffsets = new HashMap<>();
    }

    List<CheckpointOffset> getPartitionOffsets(final int partition) {
        return partitionOffsets.get(partition);
    }

    void reset(final List<Integer> partitions) {
        log.info("For topic={}, resetting to partitions={}", () -> topic, () -> partitions);

        partitionOffsets.clear();
        maxCompletedOffsets.clear();

        partitions.forEach(partition ->
                partitionOffsets.put(partition, new LinkedList<>()));
    }

    void add(final int partition, final long offset) {
        partitionOffsets.computeIfPresent(partition, (Integer key, List<CheckpointOffset> offsets) -> {
            locked(() -> offsets.add(new CheckpointOffset(offset)));
            log.debug("Added new offset={} for partition={}", () -> offset, () -> partition);
            return offsets;
        });
    }

    void complete(final int partition, final long offset) {
        partitionOffsets.computeIfPresent(partition, (Integer key, List<CheckpointOffset> offsets) -> {

            locked(() -> {
                for (final var checkpointOffset : offsets) {
                    if (checkpointOffset.offset() == offset) {
                        checkpointOffset.setCompleted(true);
                        break;
                    }
                }
            });

            log.debug("Completed offset={} for partition={}", () -> offset, () -> partition);
            return offsets;
        });
    }

    void checkpoint(final boolean async) {
        inactivityCount.incrementAndGet();

        partitionOffsets.forEach((Integer partition, List<CheckpointOffset> offsets) -> {

            locked(() -> {
                CheckpointOffset maxCompletedOffset = null;

                final var iterator = offsets.listIterator();
                while (iterator.hasNext()) {
                    final var checkpointOffset = iterator.next();

                    if (!checkpointOffset.isCompleted()) {
                        break;
                    }

                    maxCompletedOffset = checkpointOffset;
                    iterator.remove();
                }

                if (maxCompletedOffset != null) {
                    inactivityCount.set(0);
                    maxCompletedOffsets.put(
                            new TopicPartition(topic, partition),
                            new OffsetAndMetadata(maxCompletedOffset.offset() + 1));
                }
            });
        });

        if (inactivityCount.get() % FORCE_CHECKPOINT_AFTER_COUNT == 0) {
            commitOffsets(maxCompletedOffsets, async);
        }
    }

    private void commitOffsets(final Map<TopicPartition, OffsetAndMetadata> commitOffsets,
                               final boolean async) {

        if (commitOffsets.size() < 1) {
            return;
        }

        log.debug("Committing offsets async={}, {}",
                () -> async,
                () -> commitOffsets.entrySet().stream()
                        .map(entry -> {
                            final var topicPartition = entry.getKey();
                            final var offset = entry.getValue().offset() - 1;
                            return String.format("{topic=%s, partition=%s, offset=%s}",
                                    topicPartition.topic(),
                                    topicPartition.partition(),
                                    offset);
                        }).collect(Collectors.toList())
        );

        if (async) {
            commitAsync(commitOffsets);
        } else {
            commitSync(commitOffsets);
        }
    }

    private void commitAsync(final Map<TopicPartition, OffsetAndMetadata> commitOffsets) {
        kafkaConsumer.commitAsync(commitOffsets, (map, ex) -> {
            if (ex != null) {
                log.warn("Failed to commit offsets", ex);
            } else {
                log.trace("Successfully committed offsets");
            }
        });
    }

    private void commitSync(final Map<TopicPartition, OffsetAndMetadata> commitOffsets) {
        try {
            kafkaConsumer.commitSync(commitOffsets);
            log.trace("Successfully committed offsets");
        } catch (final Exception ex) {
            log.warn("Failed to commit offsets", ex);
        }
    }

    private void locked(final Action action) {
        final var start = System.nanoTime();

        while (!lock.compareAndSet(false, true)) {
        }

        log.trace("Time spent acquiring lock={} nanoseconds", () -> System.nanoTime() - start);

        action.invoke();
        lock.set(false);
    }
}
