package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import com.flexiwms.platform.infrastructure.selector.Operator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JMSSelectorTest {

    @Test
    void emptyEncodedYieldsNullDecoded() {
        JMSSelector s = new JMSSelector("");
        assertNull(s.getDecoded());
    }

    @Test
    void translatesOperatorsToSqlStyle() {
        String encoded = "a" + Operator.EQUALS.getValue() + "b";
        JMSSelector s = new JMSSelector(encoded);
        assertEquals("a = b", s.getDecoded());
    }

    @Test
    void unsupportedContainsOperatorThrows() {
        String encoded = "x" + Operator.CONTAINS.getValue() + "y";
        assertThrows(UnsupportedOperationException.class, () -> new JMSSelector(encoded));
    }
}
