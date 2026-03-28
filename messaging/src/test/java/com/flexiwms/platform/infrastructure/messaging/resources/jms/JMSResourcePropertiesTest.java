package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class JMSResourcePropertiesTest {

    @Test
    void isResourcePropertiesInstance() {
        JMSResourceProperties props = new JMSResourceProperties();
        assertNotNull(props);
        assertNotNull((ResourceProperties) props);
    }
}
