package com.flexiwms.common;


import com.flexiwms.core.handlers.Handler;
import com.flexiwms.core.handlers.HandlerProvider;
import com.flexiwms.core.handlers.HandlerSettings;
import com.flexiwms.core.handlers.ProjectionHandler;
import com.flexiwms.core.handlers.CoreHandler;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties;
import com.flexiwms.platform.infrastructure.operation.consume.FailureBehavior;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.service.FlexiWMSService;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigException;

import java.util.ArrayList;
import java.util.List;

import static com.flexiwms.common.utils.FlexiWMSResourceUtil.DEFAULT_PROPAGATION_HEADER_FILTER;

public class ProjectionService extends FlexiWMSService {

    private static final List<ProjectionHandler> handlers = new ArrayList<>();
    private static final String SOURCE = ".source";
    private static final String SINK = ".sink";
    private static final String SOURCE_ADAPTER = ".sourceadapter";
    private static final String SINK_ADAPTER = ".sinkadapter";

    private final Config appConfig;

    public ProjectionService(Config appConfig) {
        this.appConfig = appConfig;
    }

    @Override
    protected void init() {
    }

    public ProjectionService register(Class<?> type, String path) {
        return register(type, path, null);
    }

    public ProjectionService register(Class<?> type, String path, ConsumeProperties consumeProperties) {
        String source = null;
        String sink = null;
        String sourceAdapter = null;
        String sinkAdapter = null;

        if (path != null) {
            try {
                source = appConfig.getString(path + SOURCE);
                sink = appConfig.getString(path + SINK);
                sourceAdapter = appConfig.getString(path + SOURCE_ADAPTER);
                sinkAdapter = appConfig.getString(path + SINK_ADAPTER);

                HandlerSettings handlerSettings = new HandlerSettings(source, sink, sourceAdapter, sinkAdapter);
                var handler = HandlerProvider.createProjectionHandler(type, handlerSettings);

                if (consumeProperties == null) {
                    var failureBehavior = CommonConfig.ConsumerFailureBehavior.getFailureBehavior();
                    consumeProperties = defaultConsumerProperties(handler, failureBehavior);
                }

                handlers.add(new ProjectionHandler(handler, consumeProperties));
            } catch (ConfigException.Missing ex) {
                if (source != null || sink != null || sourceAdapter != null || sinkAdapter != null) {
                    var msg = String.format(
                            "The projection is missing a required configuration. source=%s, sink=%s, sourceVendor=%s, sinkVendor=%s",
                            source, sink, sourceAdapter, sinkAdapter
                    );
                    throw new NonTransientException(msg);
                }
            }
        }

        return this;
    }

    public ProjectionService register(CoreHandler<?, ?> handler, ConsumeProperties consumeProperties) {
        if (consumeProperties == null) {
            var failureBehavior = CommonConfig.ConsumerFailureBehavior.getFailureBehavior();
            consumeProperties = defaultConsumerProperties(handler, failureBehavior);
        }

        handlers.add(new ProjectionHandler(handler, consumeProperties));
        return this;
    }

    @Override
    protected void start() throws Exception {
        for (var projectionHandler : handlers) {
            var handler = projectionHandler.getHandler();
            ConsumeProperties properties = projectionHandler.getConsumeProperties();
            var retryPolicy = CommonConfig.WriteRetry.retryPolicy.get();

            var writeProperties = new WriteProperties.WritePropertiesBuilder()
                    .withName(handler.getHandlerName())
                    .withRetryPolicy(retryPolicy)
                    .build();

            handler.run(properties, writeProperties);
        }
    }

    @Override
    protected void shutdown() {
    }

    private ConsumeProperties defaultConsumerProperties(Handler<?, ?> handler,
                                                        FailureBehavior failureBehavior) {
        return new ConsumeProperties.ConsumePropertiesBuilder()
                .withName(handler.getHandlerName())
                .withFailureBehavior(failureBehavior)
                .withPropagatedHeaderFilter(DEFAULT_PROPAGATION_HEADER_FILTER)
                .build();
    }
}
