package com.flexiWMS.common.utils;

import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.flexiWMS.common.CommonConfig;
import com.flexiWMS.common.unitconversion.config.HandlerConsumerConfig;
import com.flexiWMS.common.unitconversion.config.HandlerWriterConfig;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties.ConsumePropertiesBuilder;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties.WritePropertiesBuilder;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;

import javax.ws.rs.container.AsyncResponse;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class HandlerHelper {

    private static final HandlerHelper instance = new HandlerHelper();
    private static Map<String, WritePropertiesBuilder> handlerWriteBuilderConfigs = new HashMap<>();
    private static Map<String, ConsumePropertiesBuilder> handlerConsumeBuilderConfigs = new HashMap<>();

    private HandlerHelper() {
    }

    public static HandlerHelper getInstance() {
        return instance;
    }

    public void initializeHandlerConsumerAndWriters() {
        setupHandlerWriters();
        setupHandlerConsumers();
    }

    private void setupHandlerConsumers() {
        CommonConfig.Handlers.handlerConsumerConfigs.get()
                .map(configs -> JsonHelper.getInstance()
                        .deserializeAsList(HandlerConsumerConfig.class, configs))
                .orElse(Collections.emptyList())
                .forEach(handlerConfig ->
                        handlerConsumeBuilderConfigs.put(handlerConfig.getName(),
                                handlerConfig.getConsumePropertiesBuilder()));
    }

    private void setupHandlerWriters() {
        CommonConfig.Handlers.handlerWriterConfigs.get()
                .map(configs -> JsonHelper.getInstance()
                        .deserializeAsList(HandlerWriterConfig.class, configs))
                .orElse(Collections.emptyList())
                .forEach(handlerConfig ->
                        handlerWriteBuilderConfigs.put(handlerConfig.getName(),
                                handlerConfig.getWritePropertiesBuilder()));
    }

    public ConsumePropertiesBuilder getConsumePropertiesBuilderForHandler(String handlerName) {
        if (handlerConsumeBuilderConfigs.containsKey(handlerName)) {
            return handlerConsumeBuilderConfigs.get(handlerName);
        }
        return null;
    }

    public WritePropertiesBuilder getWritePropertiesBuilderForHandler(String handlerName) {
        if (handlerWriteBuilderConfigs.containsKey(handlerName)) {
            return handlerWriteBuilderConfigs.get(handlerName);
        }
        return null;
    }

    public static CacheLoader<String, AsyncResponse> getCacheLoader(LoadingCache<String, AsyncResponse> asyncLoadingCache) {
        return new CacheLoader<>() {
            @Override
            public AsyncResponse load(String key) {
                return asyncLoadingCache.getIfPresent(key);
            }
        };
    }

    public static boolean checkIfPresent(Object object) {
        if (object instanceof Optional && !((Optional<?>) object).isPresent()) {
            return false;
        }
        return Optional.ofNullable(object).isPresent();
    }
}
