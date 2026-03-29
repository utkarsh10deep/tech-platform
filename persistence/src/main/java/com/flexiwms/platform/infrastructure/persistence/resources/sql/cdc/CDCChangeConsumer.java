package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;


import com.fasterxml.jackson.databind.JsonNode;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeCoordinator;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.ChangeRecord;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.OperationType;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.Payload;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import io.debezium.connector.sqlserver.Lsn;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

class CDCChangeConsumer implements DebeziumEngine.ChangeConsumer<ChangeEvent<String, String>> {

    private static final Logger log = LogManager.getLogger(CDCChangeConsumer.class);

    private static final String ISOLATION_BOUNDARY_TAG =
            Settings.getInstance().getIsolationBoundaryTag().getValue();

    private final CDCCheckpointHelper checkpointHelper;
    private final String primaryKey;
    private final boolean supportDeletions;
    private ConsumeCoordinator consumeCoordinator;
    private DebeziumEngine<ChangeEvent<String, String>> engine;
    private AtomicBoolean isCancelled;
    private AtomicBoolean manualCommit;
    private long counter;
    private ConsumeInformation consumeInformation;

    public CDCChangeConsumer(ConsumeInformation consumeInformation,
                             CDCCheckpointHelper checkpointHelper,
                             String primaryKey,
                             boolean supportDeletions) {
        this.checkpointHelper = checkpointHelper;
        this.isCancelled = new AtomicBoolean();
        this.manualCommit = new AtomicBoolean();
        this.counter = 0;
        this.primaryKey = primaryKey;
        this.supportDeletions = supportDeletions;
        this.consumeInformation = consumeInformation;
    }

    public void consumeCoordinator(ConsumeCoordinator consumeCoordinator) {
        this.consumeCoordinator = consumeCoordinator;
    }

    public void engine(DebeziumEngine<ChangeEvent<String, String>> engine) {
        this.engine = engine;
    }

    public void cancelled(boolean isCancelled) {
        this.isCancelled.set(isCancelled);
    }

    public void manualCommit(boolean manualCommit) {
        this.manualCommit.set(manualCommit);
    }

    @Override
    public void handleBatch(List<ChangeEvent<String, String>> records,
                            DebeziumEngine.RecordCommitter<ChangeEvent<String, String>> committer) {

        checkpointHelper.debeziumCommitter(committer);

        if (isCancelled.get()) {
            checkpointHelper.cancel();
            try {
                this.engine.close();
            } catch (IOException ex) {
                throw new NonTransientException("Failed to close cdc pipeline", ex);
            }
            return;
        }

        for (ChangeEvent<String, String> r : records) {
            if (r.value() != null) {
                consumeCoordinatorPublish(committer, r);
            }
        }

        if (manualCommit.get()) {
            checkpointHelper.commit();
            manualCommit.set(false);
        }
    }

    private void consumeCoordinatorPublish(
            DebeziumEngine.RecordCommitter<ChangeEvent<String, String>> committer,
            ChangeEvent<String, String> r) {

        ChangeRecord changeRecord =
                JsonHelper.getInstance().deserializeFromString(ChangeRecord.class, r.value());

        var payload = changeRecord.getPayload();
        var operation = payload.getOp();

        if (operation != null && operation != OperationType.fallbackValue()) {

            boolean isDeleteEvent = OperationType.D == operation;

            if (isDeleteEvent && !supportDeletions) {
                try {
                    committer.markProcessed(r);
                } catch (InterruptedException e) {
                    log.warn("Failed to mark offset for {}", r, e);
                    Thread.currentThread().interrupt();
                }
            } else {
                counter++;
                processRecordPayload(r, isDeleteEvent, payload, operation);
            }
        } else {
            try {
                committer.markProcessed(r);
            } catch (InterruptedException e) {
                log.warn("Failed to mark offset for {}", r, e);
                Thread.currentThread().interrupt();
            }
        }
    }

    private void processRecordPayload(ChangeEvent<String, String> r,
                                      boolean isDeleteEvent,
                                      Payload payload,
                                      OperationType operation) {

        var source = payload.getSource();

        var timestamp = ZonedDateTime.ofInstant(
                Instant.ofEpochMilli(source.getTsMs()),
                ZoneOffset.UTC);

        var lsn = Lsn.valueOf(source.getChangeLsn());

        var data = isDeleteEvent ? payload.getBefore() : payload.getAfter();
        final var id = data.get(primaryKey).asText();

        final var partitionKey =
                consumeInformation.getPartitionId()
                        .apply(new Message.Metadata())
                        .orElse(null);

        final String partitionId =
                Optional.ofNullable(partitionKey)
                        .map(data::get)
                        .map(JsonNode::asText)
                        .orElse(null);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("operation", operation);

        if (StringUtils.isNotBlank(ISOLATION_BOUNDARY_TAG)) {
            metadata.put(Settings.ISOLATION_BOUNDARY_TAG, ISOLATION_BOUNDARY_TAG);
        }

        final var resourceProperties = new CDCProperties(counter, lsn);

        final var message =
                MessagePool.getInstance()
                        .get()
                        .setName("")
                        .setId(id)
                        .addMetadata(metadata)
                        .setResourceProperties(resourceProperties)
                        .setTimestamp(timestamp)
                        .setPartitionId(partitionId)
                        .setData(JsonHelper.getInstance().serializeToBytes(data));

        checkpointHelper.add(counter, r);
        consumeCoordinator.publish(message);
    }
}
