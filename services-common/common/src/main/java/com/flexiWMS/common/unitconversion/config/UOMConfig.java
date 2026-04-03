package com.flexiWMS.common.unitconversion.config;

import com.flexiWMS.common.unitconversion.uom.CubeUOM;
import com.flexiWMS.common.unitconversion.uom.LinearUOM;
import com.flexiWMS.common.unitconversion.uom.UnitConfig;
import com.flexiWMS.common.unitconversion.uom.WeightUOM;

public class UOMConfig {

    private String linearUOM;
    private String cubeUOM;
    private String weightUOM;

    public String getLinearUOM() {
        return linearUOM;
    }

    public UOMConfig setLinearUOM(String linearUOM) {
        this.linearUOM = linearUOM;
        return this;
    }

    public String getCubeUOM() {
        return cubeUOM;
    }

    public UOMConfig setCubeUOM(String cubeUOM) {
        this.cubeUOM = cubeUOM;
        return this;
    }

    public String getWeightUOM() {
        return weightUOM;
    }

    public UOMConfig setWeightUOM(String weightUOM) {
        this.weightUOM = weightUOM;
        return this;
    }

    public UnitConfig getUnitConfig() {
        return UnitConfig.UnitConfigBuilder.anUnitConfig()
                .withCubeUOM(CubeUOM.getCubeUOMFromUnit(cubeUOM))
                .withWeightUOM(WeightUOM.getWeightUOMFromUnit(weightUOM))
                .withLinearUOM(LinearUOM.getLinearUOMFromUnit(linearUOM))
                .build();
    }

    @Override
    public String toString() {
        return "UOMConfig{" +
                "linearUOM='" + linearUOM + '\'' +
                ", cubeUOM='" + cubeUOM + '\'' +
                ", weightUOM='" + weightUOM + '\'' +
                '}';
    }
}
