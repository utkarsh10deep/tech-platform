package com.flexiwms.core.handlers;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.LoadingCache;
import com.flexiWMS.common.CommonConfig;
import com.flexiwms.core.handlers.data.CacheProperties;
import com.flexiwms.core.handlers.data.HandlerProperties;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteProperties;
import com.flexiwms.platform.infrastructure.operation.write.Writer;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.util.Strings;

import javax.ws.rs.container.AsyncResponse;
import javax.ws.rs.core.Response;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static com.flexiWMS.common.utils.HandlerHelper.checkIfPresent;
import static com.flexiWMS.common.utils.HandlerHelper.getCacheLoader;

public class SyncToAsyncHandler<D, H> extends CoreHandler<D, H> {

    private static final Logger log = LogManager.getLogger(SyncToAsyncHandler.class);

    public static final String REQUEST_ID = "requestId";
    public static final String CALLER_ID = "callerId";

    private static LoadingCache<String, AsyncResponse> asyncLoadingCache;
    private static WriteProperties writeProperties;

    public SyncToAsyncHandler(HandlerProperties<D, H> handlerProperties,
                              CacheProperties cacheProperties) {
        super(handlerProperties.source(),
                handlerProperties.sink(),
                handlerProperties.decoded(),
                handlerProperties.handled(),
                handlerProperties.sourceAdapter(),
                handlerProperties.sinkAdapter());

        asyncLoadingCache = CacheBuilder.newBuilder()
                .maximumSize(cacheProperties.cacheSize())
                .expireAfterWrite(cacheProperties.ttlForExpiryMap(), TimeUnit.SECONDS)
                .refreshAfterWrite(cacheProperties.refreshAfterWriteValue(), TimeUnit.SECONDS)
                .build(getCacheLoader(asyncLoadingCache));

        writeProperties = new WriteProperties.WritePropertiesBuilder()
                .withName(this.getHandlerName())
                .withRetryPolicy(CommonConfig.WriteRetry.retryPolicy.get())
                .build();
    }

    @Override
    public Optional<D> decode(final Message message, final OperationContext context) {
        var requestId = StringUtils.isNotEmpty((String) message.getMetadata().get(REQUEST_ID))
                ? (String) message.getMetadata().get(REQUEST_ID)
                : Strings.EMPTY;

        context.addProperty(REQUEST_ID, requestId);
        return super.decode(message, context);
    }

    @Override
    public CompletableFuture<ConsumeResult> interpret(H handled, OperationContext context) {

        var requestId = (String) context.getProperty(REQUEST_ID);

        AsyncResponse response = asyncLoadingCache.getIfPresent(requestId);
        Message message = this.getSinkAdapter().to(handled, context);
        context.apply();

        if (response != null && response.isSuspended()) {
            response.resume(Response.status(Response.Status.OK).entity(handled).build());
            log.debug("The async response with ID:{} has been sent successfully", requestId);
        } else {
            log.warn("The async response for ID:{} has reached after the set timeout period", requestId);
        }

        message.dispose();

        return CompletableFuture.completedFuture(ConsumeResult.EMPTY);
    }

    public void publishMessage(OperationContext operationContext,
                               Message message,
                               ResourceDefinition requestSinkDefinition,
                               AsyncResponse asyncResponse,
                               long timeoutDuration) {

        var keyToResponseMap = null != operationContext.getProperty(REQUEST_ID)
                ? (String) operationContext.getProperty(REQUEST_ID)
                : message.getId();

        message.addMetadata(REQUEST_ID, keyToResponseMap);

        Optional.ofNullable(operationContext.getProperty(CALLER_ID))
                .ifPresent(callerId -> message.addMetadata(CALLER_ID, callerId));

        if (StringUtils.isNotEmpty(keyToResponseMap) && checkIfPresent(asyncResponse)) {

            asyncResponse.setTimeout(timeoutDuration, TimeUnit.SECONDS);
            asyncResponse.setTimeoutHandler(new AsyncTimeOutHandler(keyToResponseMap));

            asyncLoadingCache.put(keyToResponseMap, asyncResponse);

            Writer.write(operationContext, writeProperties, requestSinkDefinition, message)
                    .whenComplete((writeResult, ex) -> {
                        operationContext.apply();
                        if (ex == null) {
                            log.debug("Successfully wrote to {}", requestSinkDefinition.getIdentifier());
                        } else {
                            log.error("Error writing to sink:{} for the request with ID:{}",
                                    requestSinkDefinition.getIdentifier(), keyToResponseMap, ex);
                        }
                        message.dispose();
                    });

        } else {
            asyncResponse.resume(Response.status(Response.Status.INTERNAL_SERVER_ERROR.getStatusCode()).build());
            log.error("The request with ID:{} has failed due to unavailability of cache key or value",
                    keyToResponseMap);
        }
    }
}
