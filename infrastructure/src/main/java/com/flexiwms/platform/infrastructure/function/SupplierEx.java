package com.flexiwms.platform.infrastructure.function;

public interface SupplierEx<T, Ex extends Throwable> {
    T get() throws Ex;
}
