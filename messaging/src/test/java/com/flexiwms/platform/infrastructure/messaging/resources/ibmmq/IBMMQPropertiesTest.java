package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq;

import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSResourceProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IBMMQPropertiesTest {

    @Test
    void extendsJmsResourceProperties() {
        IBMMQProperties p = new IBMMQProperties();
        assertNotNull(p);
        assertTrue(p instanceof JMSResourceProperties);
    }
}
