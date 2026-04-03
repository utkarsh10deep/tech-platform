package com.flexiwms.sifter.api;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.selector.mapselector.MapSelector;
import com.flexiwms.sifter.config.SifterConfig;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

public class SifterApiConfig {

    private final String config;
    private final BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator;
    private Map<MapSelector, ResourceDefinition> selectorMap;

    public SifterApiConfig(String config,
                           BiFunction<Message, OperationContext, Map<String, Object>> expressionEvaluator) {
        this.config = config;
        this.expressionEvaluator = expressionEvaluator;
    }

    public SifterApiConfig(String config) {
        this(config, (Message m, OperationContext c) -> m.getMetadata());
        // following code returns the SifterConfig object. The SifterConfig attribute has both sourceConfigs and sinkConfig attribute,
        // but it won't be not set as part of CCM configuration for SifterApi changes. If it is set then it would be ignored.
        var sifterConfig = SifterConfig.parse(this.config);
        selectorMap = sifterConfig.getSelectorsToResourceDefinitionMap();
    }

    private List<ResourceDefinition> getSinkResourceDefinitions(Map<String, Object> metadata) {
        return this.selectorMap
                .entrySet()
                .stream()
                .filter(entry -> entry.getKey().getExpression().evaluate(metadata))
                .map(Map.Entry::getValue)
                .toList();
    }

    protected List<ResourceDefinition> getSinkResourceDefinitions(Message message, OperationContext context) {
        var metadata = getExpressionEvaluator().apply(message, context);
        return getSinkResourceDefinitions(metadata);
    }

    protected Map<MapSelector, ResourceDefinition> getSelectorMap() {
        return this.selectorMap;
    }

    protected BiFunction<Message, OperationContext, Map<String, Object>> getExpressionEvaluator() {
        return this.expressionEvaluator;
    }
}

