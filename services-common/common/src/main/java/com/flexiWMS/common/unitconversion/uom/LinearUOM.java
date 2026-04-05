package com.flexiwms.common.unitconversion.uom;

public enum LinearUOM implements UOM {

    METERS("M", 1),
    FEET("FT", 3.28084),
    INCHES("IN", 39.3701),
    CENTIMETERS("CM", 100),
    MILLIMETERS("MM", 1000);

    private final String unit;
    private final double multiplier;

    LinearUOM(String unit, double multiplier) {
        this.unit = unit;
        this.multiplier = multiplier;
    }

    public static LinearUOM getLinearUOMFromUnit(String unit) {
        switch (unit) {
            case "FT":
                return FEET;
            case "IN":
                return INCHES;
            case "M":
                return METERS;
            case "CM":
                return CENTIMETERS;
            case "MM":
                return MILLIMETERS;
            default:
                return null;
        }
    }

    public String getUnit() {
        return unit;
    }

    public double getMultiplier() {
        return multiplier;
    }
}
