package com.flexiwms.sifter.api;

import java.util.Map;
import java.util.stream.Collectors;

public class SifterApiConfigs {

    private final Map<String, SifterApiConfig> sifterApiConfigMap;

    public SifterApiConfigs(Map<String, String> configs) {
        this.sifterApiConfigMap = configs
                .entrySet()
                .stream()
                .collect(
                        Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> new SifterApiConfig(entry.getValue()),
                                (m, m1) -> m1));
    }

    protected SifterApiConfig getSifterConfig(String configName) {
        return sifterApiConfigMap.get(configName);
    }
}
