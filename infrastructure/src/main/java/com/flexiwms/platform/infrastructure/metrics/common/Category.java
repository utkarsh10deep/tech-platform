package com.flexiwms.platform.infrastructure.metrics.common;

public enum Category {

    /**
     * Unknown category.
     */
    UNKNOWN("Unknown"),

    /**
     * Latency category.
     */
    LATENCY("Latency"),

    /**
     * Counter category.
     */
    COUNTER("Counter"),

    /**
     * Checkpoint category.
     */
    CHECKPOINT("Checkpoint"),

    /**
     * Gauge category.
     */
    GAUGE("Gauge");

    private final String categoryName;

    Category(String category) {
        this.categoryName = category;
    }

    /**
     * Gets as string
     *
     * @return the category as a string, for use by the adapters
     */
    public String getAsString() {
        return this.categoryName;
    }

    @Override
    public String toString() {
        return categoryName;
    }
}

