package com.flexiwms.platform.infrastructure.persistence.resources.persistenceblackhole;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryInformation;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.persistence.resources.PersistenceResource;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.blackhole.BlackHoleOperations;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class PersistenceBlackHoleOperations extends BlackHoleOperations implements PersistenceResource {

    private static final Logger log = LogManager.getLogger(PersistenceBlackHoleOperations.class);

    private static final QueryResult EMPTY_QUERY = () -> List.of();

    @Override
    public CompletableFuture<QueryResult> execute(QueryInformation queryInfo,
                                                  ResourceDefinition resourceDefinition,
                                                  String query,
                                                  Map<String, Object> queryParameters) {
        return execute(queryInfo, resourceDefinition, query, (Object) queryParameters, Map.of());
    }

    @Override
    public CompletableFuture<QueryResult> execute(QueryInformation queryInfo,
                                                  ResourceDefinition resourceDefinition,
                                                  String query,
                                                  Object queryParameters,
                                                  Map<String, Object> additionalParameters) {

        final var blackHoleDefinition = (PersistenceBlackHoleDefinition) resourceDefinition;

        if (blackHoleDefinition.logWrite()) {
            log.info("Persistence Blackhole query={} to name={}", query, blackHoleDefinition.getName());
        }

        return CompletableFuture.completedFuture(EMPTY_QUERY);
    }
}
