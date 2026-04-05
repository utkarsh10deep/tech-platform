package com.flexiwms.common.unitconversion;

import com.flexiwms.common.unitconversion.uom.UnitConfig;

@FunctionalInterface
public interface UnitConverter {
    void convert(UnitConfig unitConfig);
}
