package com.flexiwms.platform.infrastructure.resources;

import com.flexiwms.platform.infrastructure.operation.ResourceOperations;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ResourceRegistry {

    private final static Map<Type, Supplier<ResourceOperations>> operations = new ConcurrentHashMap<>();
    private final static Map<Type, Optional<ResourceOperations>> operationsCache = new ConcurrentHashMap<>();

    public static void registerOperation(Type type, Supplier<ResourceOperations> operations) {
        ResourceRegistry.operations.put(type, operations);
    }

    public static Optional<ResourceOperations> getOperations(Type resourceDefinitionType) {
        operationsCache.computeIfAbsent(resourceDefinitionType, type -> Optional.ofNullable(operations.get(type)).map(Supplier::get));
        return operationsCache.get(resourceDefinitionType);
    }
}
