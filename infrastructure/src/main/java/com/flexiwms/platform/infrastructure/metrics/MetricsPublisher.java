package com.flexiwms.platform.infrastructure.metrics;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;

import java.time.temporal.ChronoUnit;
import java.util.concurrent.CompletableFuture;

/**
 * The type Message writer.
 */
public final class MetricsPublisher {

    /**
     * The constant FLEXIWMS_PLATFORM_METRICS_WRITER.
     */
    public static final String FLEXIWMS_PLATFORM_METRICS_WRITER = "FlexiWMS-Platform-Metrics-Writer";

    private static final MetricsConfig metricsConfig;
    private static final ResourceDefinition def;
    private static final WriteProperties writeProperties;

    static {

        metricsConfig = Settings.getInstance().getMetricsConfig();

        if (metricsConfig.isMetricsEnabled() && metricsConfig.getMetricsWriterSinkUri() == null) {
            throw new NonTransientException("Metrics Config is not set. Cannot collect metrics");
        }

        def = getResourceDefinition(metricsConfig.getMetricsWriterSinkUri());

        writeProperties =
                new WriteProperties
                        .WritePropertiesBuilder()
                        .withName(FLEXIWMS_PLATFORM_METRICS_WRITER)
                        .withRetryPolicy(
                                new RetryPolicy
                                        .FiniteRetry(
                                        new RetryPolicy.ExponentialBackoff(
                                                1,
                                                10,
                                                ChronoUnit.SECONDS),
                                        20))
                        .build();
    }

    private MetricsPublisher() {}

    public static CompletableFuture<WriteResult> publish(final Object data) {

        if (!metricsConfig.isMetricsEnabled()) {
            return CompletableFuture.completedFuture(WriteResult.EMPTY);
        }

        final var message =
                MessagePool
                        .getInstance()
                        .get()
                        .setId(UUIDUtil.newUUIDWithoutDashes())
                        .setData(data);

        final var operationContext = Tracer.startSpan();

        return Writer
                .write(operationContext, writeProperties, def, message)
                .whenComplete((result, ex) -> {
                    message.dispose();
                    operationContext.dispose();
                });
    }

    private static ResourceDefinition getResourceDefinition(final String uri) {
        return ResourceFactory.parse(uri);
    }
}
