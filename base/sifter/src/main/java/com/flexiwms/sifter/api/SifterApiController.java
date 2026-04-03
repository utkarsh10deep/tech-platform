package com.flexiwms.sifter.api;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResultItem;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.sifter.util.MessageToSinkData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class SifterApiController {

    private static final Logger log = LogManager.getLogger(SifterApiController.class);

    private final SifterApiConfigs sifterApiConfigs;
    private final WriteProperties writeProperties;

    public SifterApiController(Map<String, String> configs, WriteProperties writeProperties) {
        this.writeProperties = writeProperties;
        this.sifterApiConfigs = new SifterApiConfigs(configs);
    }

    public CompletableFuture<WriteManyResult> publish(String configName, Message message, OperationContext context) {
        List<WriteManyResultItem> failedRecords = new ArrayList<>();
        List<WriteManyResultItem> successRecords = new ArrayList<>();

        return CompletableFuture.supplyAsync(() ->
                        this.sifterApiConfigs
                                .getSifterConfig(configName)
                                .getSinkResourceDefinitions(message, context)
                                .stream()
                                .map(definition -> new MessageToSinkData(message, definition))
                                .toList()
                )
                .thenApply(list -> {
                    if (list.isEmpty()) {
                        log.info(() -> "Sifter API did not match any selector criteria");
                    }
                    return list;
                })
                .thenCompose(list ->
                        CompletableFuture.allOf(
                                list.stream()
                                        .map(sinkMessage ->
                                                Writer.write(context, this.writeProperties,
                                                                sinkMessage.getMessageSink(),
                                                                sinkMessage.getMessage())
                                                        .whenComplete((result, exception) -> {
                                                            if (Objects.nonNull(exception)) {
                                                                log.debug(() -> "Failed to publish messages on {} topic with exception," +
                                                                        sinkMessage.getMessageSink().getIdentifier(), exception);
                                                                failedRecords.add(new WriteManyResultItem(result, new RuntimeException(exception)));
                                                            } else {
                                                                log.debug(() -> "Successfully publish messages on {}" +
                                                                        sinkMessage.getMessageSink().getIdentifier() + " topic.");
                                                                successRecords.add(new WriteManyResultItem(result, null));
                                                            }
                                                        })
                                        )
                                        .toArray(CompletableFuture[]::new)
                        ).thenApply(v -> new WriteManyResult(failedRecords, successRecords))
                );
    }
}
