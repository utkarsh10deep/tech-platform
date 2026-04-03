package com.flexiwms.core.handlers.data;

public record CacheProperties(
        long ttlForExpiryMap,
        long refreshAfterWriteValue,
        int cacheSize
) {}
