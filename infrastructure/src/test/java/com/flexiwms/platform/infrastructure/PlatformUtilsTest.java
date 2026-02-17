package com.flexiwms.platform.infrastructure;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlatformUtilsTest {

    @Test
    void testProcess() {
        assertEquals("hello", PlatformUtils.process("  hello  "));
        assertEquals("", PlatformUtils.process(null));
        assertEquals("test", PlatformUtils.process("test"));
    }
}

