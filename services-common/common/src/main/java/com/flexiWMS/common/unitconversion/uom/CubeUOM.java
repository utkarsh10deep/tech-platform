package com.flexiWMS.common.unitconversion.uom;

public enum CubeUOM implements UOM {

    CUBIC_METERS("CM", 1.0),
    CUBIC_DECIMETER("CD", 1000.0),
    CUBIC_INCH("CI", 61023.7),
    CUBIC_FEET("CF", 35.3147),
    CUBIC_YARDS("CY", 1.30795);

    private final double multiplier;
    private final String unit;

    CubeUOM(String unit, double multiplier) {
        this.unit = unit;
        this.multiplier = multiplier;
    }

    public static CubeUOM getCubeUOMFromUnit(String unit) {
        switch (unit) {
            case "CM":
                return CUBIC_METERS;
            case "CD":
                return CUBIC_DECIMETER;
            case "CI":
                return CUBIC_INCH;
            case "CF":
                return CUBIC_FEET;
            case "CY":
                return CUBIC_YARDS;
            default:
                return null;
        }
    }

    public double getMultiplier() {
        return multiplier;
    }

    public String getUnit() {
        return unit;
    }
}