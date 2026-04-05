package com.flexiwms.sifter;

import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.sifter.config.SifterConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.concurrent.CompletableFuture;

// Base sifter implementation
public abstract class Sifter {

    private static final Logger log = LogManager.getLogger(Sifter.class);

    private final String handlerName;
    private final SifterConfig sifterConfig;
    private WriteProperties writeProperties;

    Sifter(String handlerName, SifterConfig sifterConfig, RetryPolicy writeRetryPolicy) {
        this.handlerName = handlerName;
        this.writeProperties = buildWriteProperties(handlerName, writeRetryPolicy);
        this.sifterConfig = sifterConfig;
    }

    Sifter(String handlerName, SifterConfig sifterConfig) {
        this.handlerName = handlerName;
        this.writeProperties = buildWriteProperties(handlerName, RetryPolicy.NONE);
        this.sifterConfig = sifterConfig;
    }

    abstract void run(ConsumeProperties consumeProperties) throws URISyntaxException;

    String getHandlerName() {
        return this.handlerName;
    }

    CompletableFuture<Void> write(final OperationContext context,
                                  final ResourceDefinition sinkDefinition,
                                  final Message message) {
        context.apply();
        return Writer.write(context, writeProperties, sinkDefinition, message)
                .thenAccept(writeResult -> {})
                // When the write operation is done, a call is made to {@link ResourceHelper#whenComplete()}
                // to handle any exceptions and dispose of the cloned message
                .whenComplete((Void result, Throwable ex) -> ResourceHelper.whenComplete(context, sinkDefinition, message, ex, log));
    }

    SifterConfig getSifterConfig() {
        return sifterConfig;
    }

    private WriteProperties buildWriteProperties(String handlerName, RetryPolicy writeRetryPolicy) {
        return new WriteProperties
                .WritePropertiesBuilder()
                .withName(handlerName)
                .withRetryPolicy(writeRetryPolicy)
                .build();
    }
}