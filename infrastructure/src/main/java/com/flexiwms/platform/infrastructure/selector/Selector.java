package com.flexiwms.platform.infrastructure.selector;

public abstract class Selector {
    private final String encoded;

    protected Selector(final String encoded) {
        this.encoded = encoded;
    }

    public String getEncoded() {
        return this.encoded;
    }

    public abstract String getDecoded();

    @Override
    public String toString() {
        return getDecoded();
    }
}
