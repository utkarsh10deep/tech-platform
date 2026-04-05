package com.flexiwms.common.service;

import com.flexiwms.common.BaseService;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties.ConsumePropertiesBuilder;
import com.flexiwms.sifter.SifterHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SifterService extends BaseService {

    private static final Logger log = LogManager.getLogger(SifterService.class);

    private final List<SifterHandler> handlers = new ArrayList<>();
    private Map<String, String> handlersConfig;
    private RetryPolicy retryPolicy;
    private ConsumePropertiesBuilder consumePropertiesBuilder;

    public SifterService setHandlersConfig(Map<String, String> handlersConfig) {
        this.handlersConfig = handlersConfig;
        return this;
    }

    @Override
    protected void init() {
        for (Map.Entry<String, String> entry : handlersConfig.entrySet()) {
            handlers.add(new SifterHandler(entry.getKey(), entry.getValue(), retryPolicy));
        }
    }

    @Override
    protected void start() throws Exception {
        handlers
                .parallelStream()
                .forEach(handler -> {
                    try {
                        handler.run(
                                consumePropertiesBuilder
                                        .withName(handler.getHandlerName())
                                        .build()
                        );
                    } catch (URISyntaxException e) {
                        log.error("failed to connect for {}\n with error: {}", handler.getHandlerName(), e);
                        throw new NonTransientException(e);
                    }
                });
    }

    public SifterService setRetryPolicy(RetryPolicy retryPolicy) {
        this.retryPolicy = retryPolicy;
        return this;
    }

    public SifterService setConsumePropertiesBuilder(ConsumePropertiesBuilder consumePropertiesBuilder) {
        this.consumePropertiesBuilder = consumePropertiesBuilder;
        return this;
    }
}
