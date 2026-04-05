package com.flexiwms.sifter.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.messaging.resources.kafka.KafkaResource;
import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceFactory;
import com.flexiwms.sifter.util.ResourceUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.client.utils.URIBuilder;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DestinationSink {

    private static final String KAFKA_SCHEME = new KafkaResource().getScheme();

    // Name of the disjoint sifter handler; this will take precedence over any other name specified elsewhere.
    private String handlerName;

    // consumerGroup for the source; this will override any consumerGroup specified in the source.
    // This is only required for kafka source
    private String consumerGroup;

    // rewindOffsetByMinutes for the source; this will override any rewindOffsetByMinutes specified in the source.
    private String rewindOffsetByMinutes;

    // Selector condition for the source; this will be added to any existing selectors provided in the source.
    private String condition;

    private String sink;

    // The writeRetryPolicy to be used for writing to this destination; this will take precedence over any other policy specified elsewhere.
    private RetryPolicy writeRetryPolicy = RetryPolicy.NONE;

    public DestinationSink() {
    }

    public DestinationSink(String handlerName, String consumerGroup, String rewindOffsetByMinutes, String condition, String sink, RetryPolicy writeRetryPolicy) {
        this.handlerName = handlerName;
        this.consumerGroup = consumerGroup;
        this.rewindOffsetByMinutes = rewindOffsetByMinutes;
        this.condition = condition;
        this.sink = sink;
        this.writeRetryPolicy = writeRetryPolicy;
    }

    /**
     * Validates the configuration for the destination.
     *
     * @param source The source resource definition.
     * @throws IllegalArgumentException If the handler name is empty,
     *                                  the consumer group is empty for a Kafka source,
     *                                  or the sink is empty.
     */
    public void validate(ResourceDefinition source) throws IllegalArgumentException {
        if (StringUtils.isEmpty(this.handlerName)) {
            throw new IllegalArgumentException("handlerName is mandatory and cannot be null or empty");
        }

        if (source.getScheme().equalsIgnoreCase(KAFKA_SCHEME) && StringUtils.isEmpty(this.consumerGroup)) {
            throw new IllegalArgumentException("consumerGroup is mandatory and cannot be null or empty for kafka source");
        }

        if (StringUtils.isEmpty(this.sink)) {
            throw new IllegalArgumentException("sink is mandatory and cannot be null or empty");
        }
    }

    /**
     * Appends conditional properties to the source and returns the updated resource definition.
     *
     * @param source The source string.
     * @return The updated resource definition.
     * @throws URISyntaxException If the source string is not a valid URI.
     */
    public ResourceDefinition appendConditionalPropertiesToSource(String source) throws URISyntaxException {
        return ResourceFactory.parse(appendConditionalPropertiesToSourceAsString(source));
    }

    /**
     * Appends conditional properties to the source and returns the updated source string.
     *
     * @param source The source string.
     * @return The updated source string.
     */
    public String appendConditionalPropertiesToSourceAsString(String source) {
        String selectorString = ResourceUtil.formatSelectorString(condition);
        String[] sourceConfigArr = ResourceUtil.splitCompositeResource(source);

        List<String> updatedUris = Arrays.stream(sourceConfigArr)
                .map(uri -> processUri(uri, selectorString))
                .toList();

        // Join all updated URIs using the caret symbol and decode the final string
        return URLDecoder.decode(String.join("^", updatedUris), StandardCharsets.UTF_8);
    }

    // Processes each URI by applying the selector and additional query parameters
    private String processUri(String uri, String selectorString) {
        try {
            URI updatedUri;
            URIBuilder uriBuilder;

            // Apply selector if present
            if (StringUtils.isNotBlank(selectorString)) {
                updatedUri = ResourceUtil.appendSelectorToResourceURI(uri, selectorString);
                uriBuilder = new URIBuilder(updatedUri);
            } else {
                uriBuilder = new URIBuilder(uri);
            }

            // Append query parameters if present
            ResourceUtil.appendQueryParamIfNotBlank(uriBuilder, "rewindOffsetsByMinutes", rewindOffsetByMinutes);
            ResourceUtil.appendQueryParamIfNotBlank(uriBuilder, "consumerGroup", consumerGroup);

            return uriBuilder.build().toString();
        } catch (URISyntaxException e) {
            throw new NonTransientException("Invalid URI syntax: " + uri, e);
        }
    }

    public String getHandlerName() {
        return this.handlerName;
    }

    public String getConsumerGroup() {
        return this.consumerGroup;
    }

    public String getRewindOffsetByMinutes() {
        return this.rewindOffsetByMinutes;
    }

    public String getCondition() {
        return this.condition;
    }

    public String getSink() {
        return this.sink;
    }

    public ResourceDefinition getSinkAsResourceDefinition() {
        return ResourceFactory.parse(this.sink);
    }

    public RetryPolicy getWriteRetryPolicy() {
        return this.writeRetryPolicy;
    }
}
