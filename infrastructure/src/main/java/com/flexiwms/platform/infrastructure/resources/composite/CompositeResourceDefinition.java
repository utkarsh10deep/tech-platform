package com.flexiwms.platform.infrastructure.resources.composite;

import com.flexiwms.platform.infrastructure.resources.ConsumableDefinition;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.flexiwms.platform.infrastructure.resources.ResourceFactory.COMPOSITE_RESOURCE_DELIMITER;

public class CompositeResourceDefinition extends ConsumableResourceDefinition {

    static {
        ResourceRegistry.registerOperation(CompositeResourceDefinition.class, CompositeResourceOperations::new);
    }

    private final List<ResourceDefinition> definitions;
    private final String identifier;
    private final String uri;
    private final String scheme;

    public CompositeResourceDefinition(final List<ResourceDefinition> definitions) {
        super(false);
        checkNotNull(definitions);

        final var identifierBuilder = new StringBuilder();
        final var schemeBuilder = new StringBuilder();
        final var uriBuilder = new StringBuilder();

        this.definitions = definitions;

        this.definitions.forEach((ResourceDefinition def) -> {
            identifierBuilder.append(def.getIdentifier()).append(COMPOSITE_RESOURCE_DELIMITER);
            schemeBuilder.append(def.getScheme()).append(COMPOSITE_RESOURCE_DELIMITER);
            uriBuilder.append(def.getUri()).append(COMPOSITE_RESOURCE_DELIMITER);
        });

        this.identifier = identifierBuilder.toString();
        this.scheme = schemeBuilder.toString();
        this.uri = uriBuilder.toString();
    }

    @Override
    public String getIdentifier() {
        return identifier;
    }

    @Override
    public Optional<String> getReplayDestination() {
        if (definitions.isEmpty() || !(definitions.get(0) instanceof ConsumableDefinition)) {
            return Optional.empty();
        } else {
            return ((ConsumableDefinition) definitions.get(0)).getReplayDestination();
        }
    }

    @Override
    public String getScheme() {
        return scheme;
    }

    @Override
    public String getUri() {
        return uri;
    }

    public List<ResourceDefinition> getDefinitions() {
        return definitions;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        CompositeResourceDefinition that = (CompositeResourceDefinition) o;
        return Objects.equals(definitions, that.definitions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), definitions);
    }
}
