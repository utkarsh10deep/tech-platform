package com.flexiwms.sifter;

import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.sifter.config.SifterConfig;

import java.util.concurrent.CompletableFuture;

/**
 * This is a simple sifter handler designed for parallel message processing across different sinks within a sifter.
 * It is executed concurrently through the {@link DisjointSifterManager}
 */
public class DisjointSifter extends Sifter {

    private final ResourceDefinition source;
    private final ResourceDefinition sink;

    DisjointSifter(String handlerName,
                   SifterConfig sifterConfig,
                   ResourceDefinition source,
                   ResourceDefinition sink,
                   RetryPolicy writeRetryPolicy) {
        super(handlerName, sifterConfig, writeRetryPolicy);
        this.source = source;
        this.sink = sink;
    }

    private CompletableFuture<Void> singleStage(final Message message, final OperationContext context) {
        return write(context, sink, ResourceHelper.cloneMessage(message));
    }

    @Override
    void run(ConsumeProperties consumeProperties) {
        Consumer.consume(
                consumeProperties,
                source,
                this::singleStage
        );
    }

    ResourceDefinition getSource() {
        return source;
    }

    ResourceDefinition getSink() {
        return sink;
    }
}