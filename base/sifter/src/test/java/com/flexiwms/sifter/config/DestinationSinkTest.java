package com.flexiwms.sifter.config;

import com.flexiwms.platform.infrastructure.operation.RetryPolicy;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DestinationSinkTest {

    @Test
    void validate_requiresHandlerNameAndSink() {
        var sink = new DestinationSink(
                "",
                "cg",
                "15",
                "x==1",
                "",
                RetryPolicy.NONE
        );

        assertThrows(IllegalArgumentException.class, () -> sink.validate(resourceWithScheme("sql")));
    }

    @Test
    void validate_requiresConsumerGroupForKafkaSources() {
        var sink = new DestinationSink(
                "handler-a",
                "",
                "15",
                "x==1",
                "kafka://localhost?topic=out",
                RetryPolicy.NONE
        );

        assertThrows(IllegalArgumentException.class, () -> sink.validate(resourceWithScheme("kafka")));
    }

    @Test
    void appendConditionalPropertiesToSourceAsString_appliesSelectorAndOverrides() {
        var sink = new DestinationSink(
                "handler-a",
                "group-a",
                "10",
                "x==1",
                "kafka://localhost?topic=out",
                RetryPolicy.NONE
        );

        String updated = sink.appendConditionalPropertiesToSourceAsString(
                "kafka://localhost?topic=in&selector=old"
        );

        assertTrue(updated.contains("consumerGroup=group-a"));
        assertTrue(updated.contains("rewindOffsetsByMinutes=10"));
        assertTrue(updated.contains("selector=(x==1)-and-old"));
    }

    @Test
    void constructorAndGetters_exposeConfiguredValues() {
        var sink = new DestinationSink(
                "handler-a",
                "group-a",
                "10",
                "x==1",
                "kafka://localhost?topic=out",
                RetryPolicy.NONE
        );

        assertEquals("handler-a", sink.getHandlerName());
        assertEquals("group-a", sink.getConsumerGroup());
        assertEquals("10", sink.getRewindOffsetByMinutes());
        assertEquals("x==1", sink.getCondition());
        assertEquals("kafka://localhost?topic=out", sink.getSink());
        assertEquals(RetryPolicy.NONE, sink.getWriteRetryPolicy());
    }

    private static ResourceDefinition resourceWithScheme(String scheme) {
        return new ResourceDefinition() {
            @Override
            public String getIdentifier() {
                return scheme + "-id";
            }

            @Override
            public String getScheme() {
                return scheme;
            }

            @Override
            public String getUri() {
                return scheme + "://localhost";
            }
        };
    }
}
