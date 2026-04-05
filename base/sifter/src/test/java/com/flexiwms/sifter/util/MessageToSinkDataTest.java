package com.flexiwms.sifter.util;

import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MessageToSinkDataTest {

    @Test
    void defaultConstructor_andSetter_supportMutation() {
        var data = new MessageToSinkData();
        ResourceDefinition sink = resource("kafka");

        data.setMessage(null);

        assertNull(data.getMessage());
        assertNull(data.getMessageSink());
        data = new MessageToSinkData(null, sink);
        assertEquals(sink, data.getMessageSink());
    }

    private static ResourceDefinition resource(String scheme) {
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
