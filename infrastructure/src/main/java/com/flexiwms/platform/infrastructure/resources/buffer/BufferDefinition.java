package com.flexiwms.platform.infrastructure.resources.buffer;

import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import com.flexiwms.platform.infrastructure.resources.ResourceUtil;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.Optional;

public final class BufferDefinition extends ConsumableResourceDefinition {

    private static final String BUFFER = "buffer";

    static {
        ResourceRegistry.registerOperation(BufferDefinition.class, BufferOperations::new);
    }

    private final String name;
    private final String uri;
    private final String identifier;
    private final boolean writeSync;
    private final boolean startFromEarliest;

    private BufferDefinition(final String name,
                             final boolean startFromEarliest,
                             final boolean writeSync) {
        super(false);
        this.name = name;
        this.startFromEarliest = startFromEarliest;
        this.writeSync = writeSync;
        this.uri = String.format(
                "buffer://%s?startFromEarliest=%b&writeSync=%b",
                name,
                startFromEarliest,
                writeSync);
        this.identifier = String.format("buffer://%s", name);
    }

    public static ResourceDefinition parse(final String uriString) throws URISyntaxException {
        final var uri = new URI(uriString);
        final var parameters = ResourceUtil.parse(uriString);
        final var startFromEarliest =
                parameters.getBooleanOrDefault("startFromEarliest", true);
        final var writeSync =
                parameters.getBooleanOrDefault("writeSync", false);
        final var staticHeaders = extractStaticHeadersFromUri(parameters);

        var bufferDefinition =
                new BufferDefinition(uri.getHost(), startFromEarliest, writeSync);
        bufferDefinition.setStaticHeaders(staticHeaders);
        return bufferDefinition;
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
        return BUFFER;
    }

    @Override
    public String getUri() {
        return uri;
    }

    public String getName() {
        return name;
    }

    public boolean isStartFromEarliest() {
        return startFromEarliest;
    }

    public boolean isWriteSync() {
        return writeSync;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        BufferDefinition that = (BufferDefinition) o;
        return writeSync == that.writeSync
                && startFromEarliest == that.startFromEarliest
                && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), name, writeSync, startFromEarliest);
    }
}
