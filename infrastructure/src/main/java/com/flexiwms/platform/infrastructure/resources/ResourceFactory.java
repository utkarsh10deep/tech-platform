package com.flexiwms.platform.infrastructure.resources;

import com.google.common.collect.Maps;
import com.flexiwms.platform.infrastructure.exceptions.UnsupportedOperationException;
import com.flexiwms.platform.infrastructure.exceptions.UriParseException;
import com.flexiwms.platform.infrastructure.resources.blackhole.BlackHoleDefinition;
import com.flexiwms.platform.infrastructure.resources.buffer.BufferDefinition;
import com.flexiwms.platform.infrastructure.resources.composite.CompositeResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.function.FunctionDefinition;
import com.flexiwms.platform.infrastructure.resources.http.HttpDefinition;
import com.flexiwms.platform.infrastructure.resources.timer.TimerDefinition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ServiceLoader;
import java.util.concurrent.ConcurrentMap;

import static com.flexiwms.platform.infrastructure.utils.ConfigHelper.applySubstitutions;

public final class ResourceFactory {

    public static final String COMPOSITE_RESOURCE_DELIMITER = "^";
    private static final Logger LOGGER = LogManager.getLogger(ResourceFactory.class);
    private static final ConcurrentMap<String, Resource> registeredResources = Maps.newConcurrentMap();
    private static final ServiceLoader<Resource> loader;

    private ResourceFactory() {
        throw new IllegalStateException("Utility class");
    }

    static {
        loader = ServiceLoader.load(Resource.class);
        loader.forEach((Resource provider) -> registeredResources.putIfAbsent(provider.getScheme(), provider));
    }

    public static ResourceDefinition parse(final String uri) {
        if (uri.contains(COMPOSITE_RESOURCE_DELIMITER)) {
            final var split =
                    Arrays
                            .stream(uri.split("\\\\" + COMPOSITE_RESOURCE_DELIMITER))
                            .distinct()
                            .toList();

            final var definitions = new ArrayList<ResourceDefinition>();
            for (final var sUri : split) {
                definitions.add(parse(sUri));
            }

            return new CompositeResourceDefinition(definitions);
        }

        LOGGER.trace("Applying Substitutions to uri: {}", uri);
        var uriToParse = applySubstitutions(uri);

        try {
            String scheme = new QuiverURI(uriToParse).getScheme();

            final Resource resource = registeredResources.get(scheme);
            if (resource != null) {
                return resource.parse(uriToParse);
            }

            switch (scheme) {
                case "http", "https":
                    return HttpDefinition.parse(uriToParse);
                case "timer":
                    return TimerDefinition.parse(uriToParse);
                case "buffer":
                    return BufferDefinition.parse(uriToParse);
                case "blackhole":
                    return BlackHoleDefinition.parse(uriToParse);
                case "function":
                    return FunctionDefinition.parse(uriToParse);
                default: {
                    String errorMessage = "Given scheme not supported:" + scheme;
                    LOGGER.error(errorMessage);
                    throw new UnsupportedOperationException(errorMessage);
                }
            }
        } catch (URISyntaxException e) {
            LOGGER.error(e.getMessage());
            throw new UriParseException(uri);
        }
    }
}
