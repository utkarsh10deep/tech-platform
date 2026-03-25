package com.flexiwms.platform.infrastructure.resources.blackhole;

import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.Optional;

public class BlackHoleDefinition extends ConsumableResourceDefinition {

    private static final String BLACK_HOLE = "blackhole";

    static {
        ResourceRegistry.registerOperation(BlackHoleDefinition.class, BlackHoleOperations::new);
    }

    private final String name;
    private final String uri;
    private final String identifier;
    private final boolean logWrite;

    protected BlackHoleDefinition(final String name,
                                  final boolean logWrite) {
        super(false);
        this.name = name;
        this.logWrite = logWrite;
        this.uri = String.format("%s://%s?logWrite=%b", getScheme(), name, logWrite);
        this.identifier = String.format("%s://%s", getScheme(), name);
    }

    public static ResourceDefinition parse(final String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var parameters = ResourceUtil.parse(uriString);
        final var logWrite = parameters.getBooleanOrDefault("logWrite", false);
        return new BlackHoleDefinition(uri.getHost(), logWrite);
    }

    public String getName() {
        return name;
    }

    public boolean logWrite() {
        return logWrite;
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
        return BLACK_HOLE;
    }

    @Override
    public String getUri() {
        return uri;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        BlackHoleDefinition that = (BlackHoleDefinition) o;
        return logWrite == that.logWrite && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), name, logWrite);
    }
}
