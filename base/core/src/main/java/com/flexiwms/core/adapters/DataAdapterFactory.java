package com.flexiwms.core.adapters;

public interface DataAdapterFactory {
    DataAdapter createDataAdapter(Class... contracts);
    DataAdapter createDataAdapter();
    String getName();
}
