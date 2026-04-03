package com.flexiWMS.common.utils;

import com.flexiWMS.common.CommonConfig;
import com.flexiWMS.common.unitconversion.config.UnitConversionConfigs;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;

import java.util.function.Supplier;

public class UnitConversionCCMUtil extends CommonConfig {

    private static final String UNIT_CONVERSION_UOMS = "unit.conversion.uoms";

    public static final Supplier<UnitConversionConfigs> UNIT_CONVERSION_CONFIGS = () ->
            getScopedConfigValue(UNIT_CONVERSION_UOMS)
                    .map(unitConversionCCMConfig ->
                            JsonHelper.getInstance().deserializeFromString(UnitConversionConfigs.class, unitConversionCCMConfig))
                    .orElse(UnitConversionConfigs.getNoConversionConfig());
}
