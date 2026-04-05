package com.flexiwms.core.adapters;

import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.ConcurrentHashMap;

public class DataAdapterFactoryStore {

    private static final Logger log = LogManager.getLogger(DataAdapterFactoryStore.class);
    private static final Map<String, DataAdapterFactory> allFactories = initializeFactories();

    private DataAdapterFactoryStore() {
        throw new IllegalStateException("Utility class");
    }

    private static Map<String, DataAdapterFactory> initializeFactories() {
        ServiceLoader<DataAdapterFactory> loader = ServiceLoader.load(DataAdapterFactory.class);
        Map<String, DataAdapterFactory> allFactories = new ConcurrentHashMap<>();

        for (DataAdapterFactory factory : loader) {
            allFactories.put(factory.getName(), factory);
        }

        log.debug(String.format(
                "Found adapter factories for vendors=%s",
                String.join(",", allFactories.keySet())
        ));

        return allFactories;
    }

    public static DataAdapterFactory get(String vendorName) {
        DataAdapterFactory result = allFactories.get(vendorName);
        if (result == null) {
            throw new NonTransientException(
                    String.format("No DataAdapterFactory was implemented for vendor %s", vendorName)
            );
        }
        return result;
    }
}
