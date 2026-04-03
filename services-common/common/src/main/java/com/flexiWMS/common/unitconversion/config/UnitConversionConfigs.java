package com.flexiWMS.common.unitconversion.config;

import java.util.Collections;
import java.util.Map;

public class UnitConversionConfigs {

    private static final UnitConversionConfigs NO_CONVERSION_CONFIG =
            new UnitConversionConfigs(Collections.emptyMap());

    private Map<String, FwmsMheUOMConfig> uomConfigs;

    public UnitConversionConfigs() {
    }

    public UnitConversionConfigs(Map<String, FwmsMheUOMConfig> uomConfigs) {
        this.uomConfigs = uomConfigs;
    }

    public static UnitConversionConfigs getNoConversionConfig() {
        return NO_CONVERSION_CONFIG;
    }

    public Map<String, FwmsMheUOMConfig> getUomConfigs() {
        return uomConfigs;
    }

    public UnitConversionConfigs setUomConfigs(Map<String, FwmsMheUOMConfig> uomConfigs) {
        this.uomConfigs = uomConfigs;
        return this;
    }

    @Override
    public String toString() {
        final StringBuilder sb = new StringBuilder("UOMConfigs{");
        sb.append("uomConfigs=").append(uomConfigs);
        sb.append('}');
        return sb.toString();
    }
}
