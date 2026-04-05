package com.flexiWMS.services.common.scm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SCMSettingsTest {

    @Test
    void constructor_exposesConfiguredValues() {
        var settings = new SCMSettings("/etc/config", List.of("env", "site", "service"));

        assertEquals("/etc/config", settings.getDirectory());
        assertEquals(List.of("env", "site", "service"), settings.getConfigTreeLoadOrder());
    }
}
