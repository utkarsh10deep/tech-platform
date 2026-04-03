package com.flexiWMS.common.unitconversion.uom;

public enum WeightUOM implements UOM {

    KILOGRAMS("KG", 1.0),
    GRAMS("GM", 1000.0),
    POUNDS("LB", 2.20462);

    private final String unit;
    private final double multiplier;

    WeightUOM(String unit, double multiplier) {
        this.unit = unit;
        this.multiplier = multiplier;
    }

    public static WeightUOM getWeightUOMFromUnit(String unit) {
        switch (unit) {
            case "KG":
                return KILOGRAMS;
            case "GM":
                return GRAMS;
            case "LB":
                return POUNDS;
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
