package com.flexiwms.sifter;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.sifter.config.SifterConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * This class serves as a delegator for creating and utilizing various sifter implementations.
 * It is retained to ensure backward compatibility, as it is widely used across multiple clients.
 * Preserving this class prevents disruption and eliminates the need for client-side modifications.
 *
 * For more info follow this:
 * https://confluence.walmart.com/display/HAW/Enhancing+Sifter+for+Resilience+and+Efficiency
 */
public class SifterHandler {

    private static final Logger log = LogManager.getLogger(SifterHandler.class);

    private final Sifter sifter;
    private final BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator;

    /**
     * Creates the handler type and sets up the consumption pipeline details.
     */
    public SifterHandler(String handlerName,
                         String config,
                         RetryPolicy writeRetryPolicy,
                         BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator) {

        var sifterConfig = SifterConfig.parse(config);
        this.expressionEvaluator = expressionEvaluator;

        if (sifterConfig.isDisjoint()) {
            log.info("Disjoint mode is enabled; using the disjoint sifter handler.");
            this.sifter = new DisjointSifterManager(sifterConfig);
        } else {
            log.info("Disjoint mode is disabled; falling back to the unified sifter handler.");
            this.sifter = new UnifiedSifter(handlerName, sifterConfig, writeRetryPolicy, expressionEvaluator);
        }
    }

    public SifterHandler(String handlerName,
                         String config,
                         RetryPolicy writeRetryPolicy) {

        this(handlerName,
                config,
                writeRetryPolicy,
                (Message m, OperationContext c) -> m.getMetadata());
    }

    public void run(ConsumeProperties consumeProperties) throws URISyntaxException {
        sifter.run(consumeProperties);
    }

    public String getHandlerName() {
        return sifter.getHandlerName();
    }

    public BiFunction<Message, OperationContext, Map<String, Object>> getExpressionEvaluator() {
        return this.expressionEvaluator;
    }
}
