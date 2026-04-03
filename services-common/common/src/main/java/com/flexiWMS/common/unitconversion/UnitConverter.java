package com.flexiWMS.common.unitconversion;

import com.flexiWMS.common.unitconversion.uom.UnitConfig;

@FunctionalInterface
public interface UnitConverter {
    void convert(UnitConfig unitConfig);
}
