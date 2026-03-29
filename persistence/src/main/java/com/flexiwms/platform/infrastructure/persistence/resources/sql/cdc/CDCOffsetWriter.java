package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.persistence.operation.query.Queries;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryProperties;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.CTRecord;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.DebeziumConfig;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.ThreadUtil;

import io.debezium.config.Field;
import io.debezium.config.Instantiator;
import io.debezium.connector.sqlserver.Lsn;
import io.debezium.embedded.EmbeddedEngine;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.format.Json;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.kafka.common.config.ConfigDef;
import org.apache.kafka.connect.json.JsonConverter;
import org.apache.kafka.connect.runtime.WorkerConfig;
import org.apache.kafka.connect.storage.Converter;
import org.apache.kafka.connect.storage.FileOffsetBackingStore;
import org.apache.kafka.connect.storage.OffsetBackingStore;
import org.apache.kafka.connect.storage.OffsetStorageWriter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bouncycastle.util.encoders.Base64;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

public class CDCOffsetWriter {

    private static final Logger log = LogManager.getLogger(CDCOffsetWriter.class);

    private final OffsetStorageWriter offsetStorageWriter;
    private final OffsetBackingStore offsetBackingStore;

    public CDCOffsetWriter(Properties debeziumProperties, String namespace) {

        var internalConverterConfig = Collections.singletonMap("schemas.enable", "false");

        var keyConverter = (Converter) Instantiator.getInstance(JsonConverter.class.getName());
        keyConverter.configure(internalConverterConfig, true);

        var valueConverter = (Converter) Instantiator.getInstance(JsonConverter.class.getName());
        valueConverter.configure(internalConverterConfig, false);

        this.offsetBackingStore = new FileOffsetBackingStore(keyConverter);

        Map<String, String> workerConfig = debeziumProperties
                .entrySet()
                .stream()
                .collect(Collectors.toMap(
                        e -> (String) e.getKey(),
                        e -> (String) e.getValue()
                ));

        var config = new EmbeddedConfig(workerConfig);

        offsetBackingStore.configure(config);

        this.offsetStorageWriter =
                new OffsetStorageWriter(offsetBackingStore, namespace, keyConverter, valueConverter);
    }

    public void presetOffset(OperationContext operationContext,
                             Properties debeziumProperties,
                             SQLDefinition sqlDefinition) {

        var ctRecords = getLastChangeRecordByOffsetTime(operationContext, sqlDefinition);

        if (CollectionUtils.isNotEmpty(ctRecords)) {
            try {
                createSchemaSnapshot(debeziumProperties);
            } catch (IOException ex) {
                throw new NonTransientException("Failed to create schema snapshot to rewind offset", ex);
            }

            var ctRecord = ctRecords.get(0);

            Map<String, String> sourcePartition = new HashMap<>();
            sourcePartition.put("server",
                    debeziumProperties.getProperty(DebeziumConfig.DEB_TOPIC_PREFIX_KEY));
            sourcePartition.put("database",
                    debeziumProperties.getProperty(DebeziumConfig.DEB_DATABASE_NAME_KEY));

            Map<String, Object> sourceOffset = new HashMap<>();
            sourceOffset.put("transaction_id", null);
            sourceOffset.put("event_serial_no", Long.valueOf(ctRecord.getCommandId()));
            sourceOffset.put("commit_lsn",
                    Lsn.valueOf(Base64.decode(ctRecord.getStartLsn())).toString());
            sourceOffset.put("change_lsn",
                    Lsn.valueOf(Base64.decode(ctRecord.getEqval())).toString());

            try {
                commitOffset(sourcePartition, sourceOffset).get();
            } catch (InterruptedException | ExecutionException e) {
                Thread.currentThread().interrupt();
                throw new NonTransientException("Failed to commit given offset", e);
            }
        } else {
            log.warn("No change record exists for given time {}. CDC will start from the current time",
                    sqlDefinition::getStartFrom);
        }
    }

    private CompletableFuture<Void> commitOffset(Map<String, String> sourcePartition,
                                                 Map<String, Object> sourceOffset) {

        CompletableFuture<Void> result = new CompletableFuture<>();

        offsetBackingStore.start();

        offsetStorageWriter.offset(sourcePartition, sourceOffset);

        if (offsetStorageWriter.beginFlush()) {
            offsetStorageWriter.doFlush((Throwable ex, Void r) -> {
                offsetBackingStore.stop();
                if (ex != null) {
                    result.completeExceptionally(ex);
                } else {
                    result.complete(r);
                }
            });
        }

        return result;
    }

    private void createSchemaSnapshot(Properties debeziumProperties) throws IOException {

        AtomicBoolean terminate = new AtomicBoolean(false);

        DebeziumEngine<ChangeEvent<String, String>> engine =
                DebeziumEngine.create(Json.class)
                        .using(debeziumProperties)
                        .notifying(r -> terminate.set(true))
                        .build();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(engine);

        while (!terminate.get()) {
            ThreadUtil.sleepCurrentThread(100);
        }

        executor.shutdown();
        engine.close();
    }

    private List<CTRecord> getLastChangeRecordByOffsetTime(OperationContext operationContext,
                                                           SQLDefinition sqlDefinition) {

        var queryProperties = new QueryProperties.QueryPropertiesBuilder()
                .withName("cdc")
                .withRetryPolicy(RetryPolicy.NONE)
                .build();

        var changeTable = "cdc."
                + sqlDefinition.getTableName().replace(".", "_")
                + "_CT";

        final var query =
                "SELECT TOP 1 [__$start_lsn], [__$seqval], [__$command_id] FROM "
                        + changeTable
                        + " WHERE "
                        + sqlDefinition.getTimeField()
                        + " <= :time ORDER BY "
                        + sqlDefinition.getTimeField()
                        + " DESC";

        final var queryParams = new HashMap<String, Object>();
        queryParams.put("time", sqlDefinition.getStartFrom());

        var rd = buildSqlResourceDefinition(
                URI.create(sqlDefinition.getUri()).getHost());

        return Queries.execute(operationContext, queryProperties, rd, query, queryParams)
                .whenComplete((innerResult, ex) -> {
                    operationContext.dispose();
                    if (ex != null) {
                        log.error("Failed to fetch change data from table {} {}", () -> changeTable, () -> ex);
                        throw new NonTransientException("Failed to fetch change data from table");
                    }
                })
                .join()
                .getResults()
                .stream()
                .map(Message::getData)
                .map(bytes -> JsonHelper.getInstance().deserializeFromBytes(CTRecord.class, bytes))
                .toList();
    }

    private ResourceDefinition buildSqlResourceDefinition(String sqlHost) {
        return ResourceFactory.parse("sql://" + sqlHost + "?queryType=query");
    }

    protected static class EmbeddedConfig extends WorkerConfig {

        private static final ConfigDef CONFIG;

        protected EmbeddedConfig(Map<String, String> props) {
            super(CONFIG, props);
        }

        static {
            ConfigDef config = baseConfigDef();
            Field.group(config, "file",
                    new Field[]{EmbeddedEngine.OFFSET_STORAGE_FILE_FILENAME});
            CONFIG = config;
        }
    }
}
