package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JMSMessageWrapperPropertyNameTest {

    @Test
    void isLegalJmsPropertyNameRules() {
        assertTrue(JMSMessageWrapper.isLegalJmsPropertyName("prop1"));
        assertTrue(JMSMessageWrapper.isLegalJmsPropertyName("_x"));
        assertFalse(JMSMessageWrapper.isLegalJmsPropertyName(""));
        assertFalse(JMSMessageWrapper.isLegalJmsPropertyName(null));
        assertFalse(JMSMessageWrapper.isLegalJmsPropertyName("1bad"));
        assertFalse(JMSMessageWrapper.isLegalJmsPropertyName("a-b"));
    }
}
