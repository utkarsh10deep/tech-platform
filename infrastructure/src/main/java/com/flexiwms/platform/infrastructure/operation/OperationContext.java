package com.flexiwms.platform.infrastructure.operation;

import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.tracing.CorrelationId;
import com.flexiwms.platform.infrastructure.tracing.TraceInfo;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import com.flexiwms.platform.infrastructure.utils.ObjectPool;
import com.flexiwms.platform.infrastructure.data.ObjectPoolItemBookKeeping;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

public class OperationContext extends ObjectPoolItemBookKeeping implements ObjectPool.ObjectPoolItem<OperationContext> {

    public static final String OPERATION_HANDLER = "operationHandler";
    public static final String PROJECTION_SINK = "projectionSink";
    public static final String CONSUMED_MESSAGE_ID = "consumedMessageId";
    public static final String IS_ARCHIVAL_ENABLED = "archiveMessage";

    private final TraceInfo traceInfo = new TraceInfo();
    private final Map<String, Object> properties;
    private final Map<String, String> additionalTrace = new HashMap<>();
    private final Map<String, Object> propagatedTags = new HashMap<>();

    private ObjectPool.Disposer<OperationContext> disposer;

    protected OperationContext() {
        this.properties = new HashMap<>();
    }

    public static <T, U, R> R withContext(BiFunction<T, OperationContext, R> function, T t, U u) {
        var ctx = u instanceof OperationContext ? (OperationContext) u : Tracer.startSpan();
        ctx.apply();
        return function.apply(t, ctx);
    }

    public static <T, U, R> CompletableFuture<R> withContext(BiFutureFunction<T, OperationContext, R> function, T t, U u) {
        var ctx = u instanceof OperationContext ? (OperationContext) u : Tracer.startSpan();
        ctx.apply();
        return function.apply(t, ctx);
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    @SuppressWarnings("unchecked")
    public <T> T getProperty(String key) {
        return (T) this.properties.get(key);
    }

    public OperationContext addProperty(String key, Object value) {
        this.properties.put(key, value);
        return this;
    }

    public OperationContext addAdditionalTrace(final String key, final String value) {
        this.additionalTrace.put(key, value);
        return this;
    }

    public OperationContext addAdditionalTrace(final Map<String, Object> headers) {
        for (var entry : headers.entrySet()) {
            addAdditionalTrace(entry.getKey(), String.valueOf(entry.getValue()));
        }
        return this;
    }

    public String getAdditionalTrace(final String key) {
        return this.additionalTrace.get(key);
    }

    public Map<String, String> getAdditionalTrace() {
        return this.additionalTrace;
    }

    public String getOperationHandlerName() {
        return this.additionalTrace.get(OPERATION_HANDLER);
    }

    public OperationContext addPropagatedProperties(Map<String, Object> propagatedProperties) {
        if (propagatedProperties == null) {
            throw new IllegalArgumentException("The supplied context properties cannot be null");
        }
        this.propagatedTags.putAll(propagatedProperties);
        return this;
    }

    public Map<String, Object> getPropagatedProperties() {
        return propagatedTags;
    }

    public OperationContext addProperties(Map<String, Object> contextMetadata) {
        if (contextMetadata == null) {
            throw new IllegalArgumentException("The supplied context properties cannot be null");
        }
        this.properties.putAll(contextMetadata);
        return this;
    }

    public TraceInfo getTraceInfo() {
        return traceInfo;
    }

    public void startSpan(String spanId) {
        if (traceInfo.getTraceId().isEmpty()) {
            final var id = UUIDUtil.newUUIDWithoutDashes();
            traceInfo.setTraceId(id);
        }
        traceInfo.setSpanId(spanId);
    }

    public void apply() {
        CorrelationId.clear();
        CorrelationId.set(traceInfo.getTraceId(), traceInfo.getSpanId(), traceInfo.getParentId());
        CorrelationId.setAdditional(additionalTrace);
    }

    @Override
    public OperationContext initialize(ObjectPool.Disposer<OperationContext> disposer) {
        this.disposer = disposer;
        return this;
    }

    @Override
    public OperationContext reset() {
        traceInfo.reset();

        // Clear the thread context when done, so that it is possible to distinguish
        // writes that are part of a consume pipeline vs writes from APIs or console apps
        CorrelationId.clear();

        // clear out any possible properties stored in this context
        properties.clear();
        additionalTrace.clear();
        propagatedTags.clear();

        return this;
    }

    public void dispose() {
        if (disposer != null) {
            disposer.dispose(this);
        }
    }
}
