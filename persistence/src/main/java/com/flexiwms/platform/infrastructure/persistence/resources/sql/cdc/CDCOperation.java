package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.function.FutureConsumer;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.operation.consume.*;
import com.flexiwms.platform.infrastructure.persistence.resources.sql.SQLDefinition;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import io.debezium.engine.ChangeEvent;
import io.debezium.engine.DebeziumEngine;
import io.debezium.engine.format.Json;
import io.debezium.engine.spi.OffsetCommitPolicy;

import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

import static com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium.DebeziumConfig.DEB_SERVER_ID;

public class CDCOperation {

    public ConsumeToken consume(ConsumeInformation consumeInfo,
                                SQLDefinition sqlDefinition,
                                Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var cdcCheckpointHelper =
                new CDCCheckpointHelper(sqlDefinition.getIdentifier(),
                        Long.valueOf(sqlDefinition.getCheckpointFrequency()));
        final var cdcChangeConsumer =
                new CDCChangeConsumer(
                        consumeInfo,
                        cdcCheckpointHelper,
                        sqlDefinition.getPrimaryKey(),
                        sqlDefinition.supportDeletions());

        Objects.requireNonNull(sqlDefinition.getDebeziumConfig(), "Debezium config is null!");

        final Properties properties = sqlDefinition.getDebeziumConfig().getProperties();

        if (sqlDefinition.offsetResetRequired()) {
            CDCOffsetWriter offsetWriter =
                    new CDCOffsetWriter(
                            properties,
                            sqlDefinition.getDebeziumConfig().getProperties().getProperty(DEB_SERVER_ID));
            offsetWriter.presetOffset(OperationContextPool.create(), properties, sqlDefinition);
        }

        final var consumeToken = getConsumeToken(cdcCheckpointHelper, cdcChangeConsumer);

        var consumeCoordinator =
                new ConsumeCoordinator
                        .ConsumeCoordinatorBuilder(consumer)
                        .withOnConsume((Message message, Boolean forced) -> {
                            if (forced || sqlDefinition.getCompletionBehavior() == CompletionBehavior.AUTO) {
                                return consumeToken.complete(message);
                            } else {
                                return CompletableFuture.completedFuture(true);
                            }
                        })
                        .withOnCancel(consumeToken::cancel)
                        .withBufferSize(512)
                        .withProcessAsync(sqlDefinition.consumeAsync())
                        .withMultiProducer(false)
                        .withThreadName("cdc-" + sqlDefinition.getIdentifier() + "-Consume")
                        .withPipelineName(consumeInfo.getPipelineName())
                        .withSelector(MapSelector.createInstance(sqlDefinition.getSelector()))
                        .build();

        cdcChangeConsumer.consumeCoordinator(consumeCoordinator);
        setupAndRunEngine(cdcChangeConsumer, properties);

        if (sqlDefinition.getCheckpointBehavior() == CheckpointBehavior.AUTO) {
            cdcCheckpointHelper.start();
        }

        return consumeToken;
    }

    private static ConsumeToken getConsumeToken(CDCCheckpointHelper cdcCheckpointHelper,
                                                CDCChangeConsumer cdcChangeConsumer) {

        final FutureConsumer<Message> complete = (Message message) -> {
            final var resourceProperties = (CDCProperties) message.getResourceProperties();
            cdcCheckpointHelper.complete(resourceProperties.getLocalOffset());
            message.dispose();
            return CompletableFuture.completedFuture(true);
        };

        final var consumeToken =
                new ConsumeToken(
                        () -> cdcChangeConsumer.manualCommit(true),
                        () -> cdcChangeConsumer.cancelled(true),
                        complete);

        return consumeToken;
    }

    private void setupAndRunEngine(CDCChangeConsumer cdcChangeConsumer, Properties properties) {
        DebeziumEngine<ChangeEvent<String, String>> engine =
                DebeziumEngine.create(Json.class)
                        .using(properties)
                        .using(OffsetCommitPolicy.always())
                        .notifying(cdcChangeConsumer)
                        .build();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(engine);
        cdcChangeConsumer.engine(engine);
    }
}
