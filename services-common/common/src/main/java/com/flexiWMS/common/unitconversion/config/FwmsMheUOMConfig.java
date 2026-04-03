package com.flexiWMS.common.unitconversion.config;

public class FwmsMheUOMConfig {

    private UOMConfig mheConfig;
    private UOMConfig wmsConfig;

    public UOMConfig getMheConfig() {
        return mheConfig;
    }

    public FwmsMheUOMConfig setMheConfig(UOMConfig mheConfig) {
        this.mheConfig = mheConfig;
        return this;
    }

    public UOMConfig getWmsConfig() {
        return wmsConfig;
    }

    public FwmsMheUOMConfig setWmsConfig(UOMConfig wmsConfig) {
        this.wmsConfig = wmsConfig;
        return this;
    }

    @Override
    public String toString() {
        return "FwmsUOMConfig{" +
                "mheConfig='" + mheConfig + '\'' +
                ", wmsConfig='" + wmsConfig + '\'' +
                '}';
    }
}
