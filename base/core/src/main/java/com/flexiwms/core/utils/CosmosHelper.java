package com.flexiwms.core.utils;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CosmosHelper {

    private static final Logger log = LogManager.getLogger(CosmosHelper.class);

    private CosmosHelper() {
        throw new IllegalStateException("Utility class");
    }

    public static ResourceDefinition getReadResource(String baseUri, String documentId, String partitionId) {
        try {
            return ResourceFactory.parse(getReadUri(baseUri, documentId, partitionId));
        } catch (Exception exception) {
            log.error("Read uri had parsing issues", exception);
            throw new NonTransientException(exception);
        }
    }

    public static String getReadUri(String baseUri, String documentId, String partitionId) {
        return baseUri
                .replace("documentId={}", "documentId=" + documentId)
                .replace("partitionId={}", "partitionId=" + partitionId);
    }
}