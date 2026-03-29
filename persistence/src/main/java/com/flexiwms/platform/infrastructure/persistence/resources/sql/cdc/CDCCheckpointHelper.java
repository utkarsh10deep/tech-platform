package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;

import com.flexiwms.platform.infrastructure.utils.ThreadUtil;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static com.flexiwms.platform.infrastructure.utils.ThreadUtil.locked;

public class CDCCheckpointHelper {

    private static final Logger log = LogManager.getLogger(CDCCheckpointHelper.class);
    private static final int FORCE_CHECKPOINT_AFTER_COUNT = 250;

    private final Map<Long, ChangeEvent<String, String>> recordBook = new ConcurrentHashMap<>();
    private final Map<Long, ChangeEvent<String, String>> completedOffsets = new TreeMap<>();
    private final AtomicLong inactivityCount = new AtomicLong(0);
    private final String operationIdentifier;
    private final AtomicBoolean isCancelled = new AtomicBoolean(false);
    private final AtomicBoolean lock = new AtomicBoolean(false);
    private long expectedOffset = 1;

    private DebeziumEngine.RecordCommitter<ChangeEvent<String, String>> debeziumCommitter;
    private final Long checkpointFrequency;
    private final AtomicLong lastCommittedAt = new AtomicLong(System.currentTimeMillis());

    public CDCCheckpointHelper(String operationIdentifier, Long checkpointFrequency) {
        this.checkpointFrequency = checkpointFrequency;
        this.operationIdentifier = operationIdentifier;
    }

    public void debeziumCommitter(DebeziumEngine.RecordCommitter<ChangeEvent<String, String>> debeziumCommitter) {
        this.debeziumCommitter = debeziumCommitter;
    }

    public void complete(Long id) {
        log.debug("Marking offset for id {}", () -> id);
        locked("addCompletedCDCOffset", lock,
                () -> completedOffsets.put(id, recordBook.get(id)));
        recordBook.remove(id);
        inactivityCount.incrementAndGet();
    }

    public void commit() {
        locked("commitCDCCheckpoint", lock,
                () -> {
                    if (debeziumCommitter != null && inactivityCount.get() > 0) {
                        try {
                            log.debug("Initiating cdc offsets commit for {}", () -> operationIdentifier);
                            commitCDCOffset();
                            debeziumCommitter.markBatchFinished();
                            lastCommittedAt.set(System.currentTimeMillis());
                        } catch (InterruptedException ex) {
                            log.warn("Failed to commit offsets for {}", operationIdentifier, ex);
                        }
                    }
                });
    }

    private void commitCDCOffset() {
        var iterator = completedOffsets.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var value = entry.getValue();
            if (entry.getKey() == expectedOffset) {
                Long key = entry.getKey();
                try {
                    log.debug("Committing cdc offset with localOffset {} : record {}", () -> key, () -> value);
                    debeziumCommitter.markProcessed(value);
                    iterator.remove();
                    completedOffsets.remove(key);
                    expectedOffset++;
                    inactivityCount.decrementAndGet();
                    log.debug("Committed cdc offset succesfully with localOffset {} : record {}", () -> key, () -> value);
                } catch (InterruptedException ex) {
                    log.warn("Failed to mark offset for {}", value, ex);
                    Thread.currentThread().interrupt();
                }
            } else {
                break;
            }
        }
    }

    public void add(long localOffset, ChangeEvent<String, String> changeEvent) {
        log.debug("Adding offset to the records, localOffset {}", () -> localOffset);
        recordBook.put(localOffset, changeEvent);
    }

    public void cancel() {
        log.debug("Stopping committer for {}", () -> operationIdentifier);
        this.commit();
        this.isCancelled.set(true);
    }

    public void start() {
        final var commit = new Thread(() -> {
            log.debug("Starting debezium committer for id={}", () -> operationIdentifier);
            while (!isCancelled.get()) {
                var now = System.currentTimeMillis();
                var sinceLastLastCommit = now - lastCommittedAt.get();

                if (inactivityCount.get() >= FORCE_CHECKPOINT_AFTER_COUNT || sinceLastLastCommit >= checkpointFrequency) {
                    this.commit();
                }

                ThreadUtil.sleepCurrentThread(1000);
            }
        });
        commit.setName(String.format("Checkpoint committer |%s", operationIdentifier));
        commit.setDaemon(true);
        commit.start();
    }

    public Map<Long, ChangeEvent<String, String>> getRecordBook() {
        return recordBook;
    }

    public AtomicLong getInactivityCount() {
        return inactivityCount;
    }
}
