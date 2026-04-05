package com.flexiwms.common.unitconversion.uom;

public class UnitConfig {

    public static final UnitConfig NO_CONVERSION_CONFIG = new UnitConfig();

    private final WeightUOM weightUOM;
    private final CubeUOM cubeUOM;
    private final LinearUOM linearUOM;

    private UnitConfig() {
        this(null, null, null);
    }

    private UnitConfig(WeightUOM weightUOM, CubeUOM cubeUOM, LinearUOM linearUOM) {
        this.weightUOM = weightUOM;
        this.cubeUOM = cubeUOM;
        this.linearUOM = linearUOM;
    }

    public static UnitConfig getNoConversionConfig() {
        return NO_CONVERSION_CONFIG;
    }

    public WeightUOM getWeightUOM() {
        return weightUOM;
    }

    public CubeUOM getCubeUOM() {
        return cubeUOM;
    }

    public LinearUOM getLinearUOM() {
        return linearUOM;
    }

    public static final class UnitConfigBuilder {

        private WeightUOM weightUOM;
        private CubeUOM cubeUOM;
        private LinearUOM linearUOM;

        private UnitConfigBuilder() {
        }

        public static UnitConfigBuilder anUnitConfig() {
            return new UnitConfigBuilder();
        }

        public UnitConfigBuilder withWeightUOM(WeightUOM weightUOM) {
            this.weightUOM = weightUOM;
            return this;
        }

        public UnitConfigBuilder withCubeUOM(CubeUOM cubeUOM) {
            this.cubeUOM = cubeUOM;
            return this;
        }

        public UnitConfigBuilder withLinearUOM(LinearUOM linearUOM) {
            this.linearUOM = linearUOM;
            return this;
        }

        public UnitConfig build() {
            if (weightUOM == null && cubeUOM == null && linearUOM == null) {
                return NO_CONVERSION_CONFIG;
            }
            return new UnitConfig(weightUOM, cubeUOM, linearUOM);
        }
    }
}
