package com.flexiwms.platform.infrastructure.utils;

public class ObjectPoolSettings {

    private boolean detachWashEnable;
    private int numOfConsumers = 2;
    private int bufferSize = 1024;

    public boolean isDetachWashEnable() {
        return detachWashEnable;
    }

    public void setDetachWashEnable(final boolean detachWashEnable) {
        this.detachWashEnable = detachWashEnable;
    }

    public int getNumOfConsumers() {
        return numOfConsumers;
    }

    public void setNumOfConsumers(final int numOfConsumers) {
        this.numOfConsumers = numOfConsumers;
    }

    public int getBufferSize() {
        return bufferSize;
    }

    public void setBufferSize(final int bufferSize) {
        this.bufferSize = bufferSize;
    }
}
