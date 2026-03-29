package com.flexiWMS.services.common.scm;

import java.util.List;

public class SCMSettings {

    private final String directory;
    private final List<String> configTreeLoadOrder;

    public SCMSettings(final String directory,
                       final List<String> configTreeLoadOrder) {
        this.directory = directory;
        this.configTreeLoadOrder = configTreeLoadOrder;
    }

    public String getDirectory() {
        return directory;
    }

    public List<String> getConfigTreeLoadOrder() {
        return configTreeLoadOrder;
    }
}
