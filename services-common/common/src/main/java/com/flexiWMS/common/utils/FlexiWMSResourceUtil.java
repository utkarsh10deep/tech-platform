package com.flexiwms.common.utils;

import com.flexiwms.common.CommonConfig;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.MissingConfigurationException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeProperties.ConsumePropertiesBuilder;
import com.flexiwms.platform.infrastructure.operation.consume.PropagatableHeader;
import com.flexiwms.platform.infrastructure.operation.consume.PropertiesHeader;
import com.flexiwms.platform.infrastructure.operation.consume.TraceableHeader;
import com.flexiwms.platform.infrastructure.operation.read.ReadProperties;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.read.Reader;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.platform.api.config.PlatformAPISettings;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class FlexiWMSResourceUtil {

    public static final PropagatableHeader DEFAULT_PROPAGATION_HEADER_FILTER = x -> true;
    public static final TraceableHeader DEFAULT_TRACEABLE_HEADER_FILTER = x -> false;
    public static final PropertiesHeader DEFAULT_PROPERTIES_HEADER_FILTER = x -> false;

    private FlexiWMSResourceUtil() {
    }

    public static final java.util.function.Consumer<WriteResult> EMPTY_CONSUMER = writeResult -> {
    };

    private static Logger log = LogManager.getLogger(FlexiWMSResourceUtil.class);

    @Deprecated(since = "10.4.0", forRemoval = true)
    public static CompletableFuture<Optional<Message>> read(final OperationContext context,
                                                            final String name,
                                                            final ResourceDefinition resourceDefinition,
                                                            final ReadProperties readProperties) {
        return read(context, resourceDefinition, readProperties);
    }

    public static CompletableFuture<Optional<Message>> read(final OperationContext context,
                                                            final ResourceDefinition resourceDefinition,
                                                            final ReadProperties readProperties) {
        log.debug("Reading from uri={}", resourceDefinition::getUri);
        final var completeRead = Reader.read(context, readProperties, resourceDefinition);
        return completeRead.thenApply((ReadResult readResult) -> {
            context.apply();
            log.debug("Finished reading from uri={}", resourceDefinition::getUri);

            readResult.getResult()
                    .flatMap(Message::getVersion)
                    .ifPresent(version -> context.addProperty("version", version));
            return readResult.getResult();
        });
    }

    public static ResourceDefinition getResourceDefinition(String configKey) {
        return ResourceFactory.parse(
                CommonConfig.getScopedConfigValue(configKey)
                        .orElseThrow(() -> new MissingConfigurationException(configKey)));
    }

    public static ConsumePropertiesBuilder getDefaultConsumePropertiesBuilder() {
        return new ConsumePropertiesBuilder()
                .withFailureBehavior(CommonConfig.ConsumerFailureBehavior.getFailureBehavior())
                .withPropagatedHeaderFilter(getPropagatableHeaderFilterWithExclusionApplied(CommonConfig.Site.excludedHeaders.get()))
                .withTraceableHeaderFilter(getTraceableHeaderFilter(CommonConfig.Site.traceableHeaders.get()))
                .withPropertiesHeaderFilter(getPropertiesHeaderFilter(CommonConfig.Site.propertiesHeaders.get()));
    }

    public static PlatformAPISettings getDefaultPlatformApiSettings() {
        return PlatformAPISettings.getInstance()
                .setPropagatedHeaders(getApiPropagatableHeaderFilterWithExclusionApplied(CommonConfig.Site.excludedHeaders.get()))
                .setTraceableHeaders(getTraceableHeaderFilter(CommonConfig.Site.traceableHeaders.get()))
                .setPropertiesHeaders(getPropertiesHeaderFilter(CommonConfig.Site.propertiesHeaders.get()));
    }

    private static PropagatableHeader getApiPropagatableHeaderFilterWithExclusionApplied(List<String> excludedHeaderFilterList) {
        var exclusionHeaderFilterListWithDefaultHttpHeaders = new ArrayList<>(Arrays.asList(Constants.DefaultHttpHeaders));
        exclusionHeaderFilterListWithDefaultHttpHeaders.addAll(excludedHeaderFilterList);
        return exclusionHeaderFilterListWithDefaultHttpHeaders.isEmpty()
                ? DEFAULT_PROPAGATION_HEADER_FILTER
                : (String key) -> !exclusionHeaderFilterListWithDefaultHttpHeaders.contains(key);
    }

    private static PropagatableHeader getPropagatableHeaderFilterWithExclusionApplied(List<String> excludedHeaderFilterList) {
        return excludedHeaderFilterList.isEmpty()
                ? DEFAULT_PROPAGATION_HEADER_FILTER
                : (String key) -> !excludedHeaderFilterList.contains(key);
    }

    private static TraceableHeader getTraceableHeaderFilter(List<String> traceableHeaderFilterList) {
        return traceableHeaderFilterList.isEmpty()
                ? DEFAULT_TRACEABLE_HEADER_FILTER
                : traceableHeaderFilterList::contains;
    }

    public static PropertiesHeader getPropertiesHeaderFilter(List<String> propertiesHeaderFilterList) {
        return propertiesHeaderFilterList.isEmpty()
                ? DEFAULT_PROPERTIES_HEADER_FILTER
                : propertiesHeaderFilterList::contains;
    }
}
