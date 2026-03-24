package com.flexiwms.platform.infrastructure.resources.function;

import com.flexiwms.platform.infrastructure.exceptions.MissingConfigurationException;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class FunctionDefinition extends ConsumableResourceDefinition {
    private static final String FUNCTION_SCHEME = "function";

    static {
        ResourceRegistry.registerOperation(FunctionDefinition.class, FunctionOperations::new);
    }

    private final String typeName;
    private final String methodName;
    private final String identifier;
    private final String uri;

    private FunctionDefinition(final String typeName, final String methodName) {
        super(false);

        this.typeName = typeName;
        this.methodName = methodName;
        this.identifier = typeName + "_" + methodName;
        this.uri = String.format("%s://%s?methodName=%s", FUNCTION_SCHEME, typeName, methodName);
    }

    public static ResourceDefinition parse(final String uriString) {
        final var uri = URI.create(uriString);
        final var typeName = uri.getAuthority();
        final var parameters = ResourceUtil.parse(uriString);
        final var methodName = parameters.getString("methodName")
                .orElseThrow(() -> new MissingConfigurationException("methodName is required"));
        final var consumeAsync = parameters.getBooleanOrDefault("consumeasync", false);
        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        final var definition = new FunctionDefinition(typeName, methodName);
        definition.setConsumeAsync(consumeAsync);
        definition.setStaticHeaders(staticHeaders);
        return definition;
    }

    public String getTypeName() {
        return typeName;
    }

    public String getMethodName() {
        return methodName;
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public Optional<String> getReplayDestination() {
        return Optional.empty();
    }

    @Override
    public String getScheme() {
        return FUNCTION_SCHEME;
    }

    @Override
    public String getUri() {
        return uri;
    }

    @Override
    public Map<String, Object> getStaticHeaders() {
        return Collections.unmodifiableMap(super.getStaticHeaders());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        FunctionDefinition that = (FunctionDefinition) o;
        return Objects.equals(typeName, that.typeName)
                && Objects.equals(methodName, that.methodName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), typeName, methodName);
    }
}
