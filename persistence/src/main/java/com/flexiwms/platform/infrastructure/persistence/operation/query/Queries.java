package com.flexiwms.platform.infrastructure.persistence.operation.query;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.function.BiFutureFunction;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.persistence.resources.PersistenceResource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.tracing.Tracer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.utils.MeasureUtil.withMeasure;

public final class Queries {

    private static final Logger log = LogManager.getLogger(Queries.class);

    private Queries() {
    }

    public static CompletableFuture<QueryResult> execute(final QueryProperties properties,
                                                         final ResourceDefinition rd,
                                                         final String query,
                                                         final Map<String, Object> queryParameters) {
        return executeQuery(Tracer.followOrStartSpan(), properties, rd, query, queryParameters, Collections.emptyMap());
    }

    public static CompletableFuture<QueryResult> execute(final QueryProperties properties,
                                                         final ResourceDefinition rd,
                                                         final String query,
                                                         final Object queryParameters,
                                                         final Map<String, Object> additionalQueryParameters) {
        return executeQuery(Tracer.followOrStartSpan(), properties, rd, query, queryParameters, additionalQueryParameters);
    }

    public static CompletableFuture<QueryResult> executeQuery(final OperationContext context,
                                                              final QueryProperties properties,
                                                              final ResourceDefinition rd,
                                                              final String query,
                                                              final Object queryParameters,
                                                              final Map<String, Object> additionalQueryParameters) {
        return execute(context, properties, rd, query, queryParameters, additionalQueryParameters)
                .whenComplete((QueryResult r, Throwable ex) -> context.dispose());
    }

    public static CompletableFuture<QueryResult> execute(final OperationContext context,
                                                         final QueryProperties properties,
                                                         final ResourceDefinition rd,
                                                         final String query,
                                                         final Map<String, Object> queryParameters) {
        return execute(context, properties, rd, query, queryParameters, Collections.emptyMap());
    }

    public static CompletableFuture<QueryResult> execute(final OperationContext context,
                                                         final QueryProperties properties,
                                                         final ResourceDefinition rd,
                                                         final String query,
                                                         final Object queryParameters,
                                                         final Map<String, Object> additionalQueryParameters) {

        context.apply();

        final var operations = (PersistenceResource) ResourceRegistry.getOperations(rd.getClass())
                .orElseThrow(() ->
                        new UnsupportedOperationException(String.format("Operations are not implemented for resource %s",
                                rd.getClass().getName())));

        final var queryOperation = (Supplier<CompletableFuture<QueryResult>>) () -> {

            final var queryResult = new CompletableFuture<QueryResult>();
            final var name = Strings.isNullOrEmpty(properties.getName()) ? context.getOperationHandlerName() : properties.getName();

            final var operation = (BiFutureFunction<ResourceDefinition, OperationContext, QueryResult>) (ResourceDefinition def, OperationContext ctx) -> {
                ctx.apply();
                log.debug("Query started");
                if (additionalQueryParameters.isEmpty() && queryParameters instanceof Map) {
                    return operations.execute(properties.getQueryInfo(), def, query, (Map<String, Object>) queryParameters);
                } else {
                    return operations.execute(properties.getQueryInfo(), def, query, queryParameters, additionalQueryParameters);
                }
            };

            withMeasure(operation, OperationConstants.QUERIES_GROUP, OperationConstants.QUERIES_ELAPSED_TIME, name)
                    .apply(rd, context)
                    .whenComplete((QueryResult result, Throwable ex) -> {
                        if (ex == null) {
                            log.debug("Query completed");
                            queryResult.complete(result);
                        } else {
                            queryResult.completeExceptionally(ex);
                        }
                    });

            return queryResult;
        };

        return properties
                .getRetryPolicy()
                .execute(context, queryOperation);
    }
}
