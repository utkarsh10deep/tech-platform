package com.flexiwms.sifter;

import com.flexiwms.core.utils.ResourceHelper;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.Consumer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import com.flexiwms.sifter.config.SifterConfig;
import com.flexiwms.sifter.util.MessageToSinkData;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

public class UnifiedSifter extends Sifter {

    private final BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator;
    private Map<MapSelector, ResourceDefinition> selectorMap;

    UnifiedSifter(String handlerName,
                  SifterConfig sifterConfig,
                  RetryPolicy writeRetryPolicy,
                  BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator) {
        super(handlerName, sifterConfig, writeRetryPolicy);
        this.expressionEvaluator = expressionEvaluator;
        this.selectorMap = sifterConfig.getSelectorsToResourceDefinitionMap();
    }

    @Override
    void run(ConsumeProperties consumeProperties) throws URISyntaxException {
        var sifterConfig = getSifterConfig();
        selectorMap = sifterConfig.getSelectorsToResourceDefinitionMap();
        ResourceDefinition sourceDefinition = sifterConfig.getSource();
        Consumer.consume(consumeProperties, sourceDefinition, this::singleStage);
    }

    private CompletableFuture<Void> singleStage(final Message message, final OperationContext context) {
        List<MessageToSinkData> messages = new ArrayList<>();

        // Apply expression evaluator to extract metadata map
        final var messageMap = expressionEvaluator.apply(message, context);

        selectorMap.forEach((MapSelector selector, ResourceDefinition resourceDefinition) -> {
            if (selector.getExpression().evaluate(messageMap)) {
                messages.add(new MessageToSinkData(message, resourceDefinition));
            }
        });

        return writeMessages(messages, context);
    }

    private CompletableFuture<Void> writeMessages(List<MessageToSinkData> messages, OperationContext context) {
        return CompletableFuture.allOf(
                messages.stream()
                        .map(m -> write(context,
                                m.getMessageSink(),
                                ResourceHelper.cloneMessage(m.getMessage())))
                        .toArray((IntFunction<CompletableFuture<?>[]>) CompletableFuture[]::new)
        );
    }
}
