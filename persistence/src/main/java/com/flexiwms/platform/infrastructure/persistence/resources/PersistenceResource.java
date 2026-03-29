package com.flexiwms.platform.infrastructure.persistence.resources;

import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryInformation;
import com.flexiwms.platform.infrastructure.persistence.operation.query.QueryResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface PersistenceResource extends ResourceOperations {

    CompletableFuture<QueryResult> execute(QueryInformation queryInformation, ResourceDefinition resourceDefinition,
                                           String query, Object queryParameters, Map<String, Object> additionalParameters);
    CompletableFuture<QueryResult> execute(QueryInformation queryInformation, ResourceDefinition resourceDefinition,
                                           String query, Map<String, Object> queryParameters);
}
