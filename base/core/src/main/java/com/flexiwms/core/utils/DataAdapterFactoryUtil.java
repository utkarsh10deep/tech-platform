package com.flexiwms.core.utils;

import com.google.common.collect.Multimap;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class DataAdapterFactoryUtil {

    private DataAdapterFactoryUtil() {
        throw new IllegalStateException("Utility class");
    }

    public static Map<String, Class<?>> extractIdentifierContractMapping(
            Multimap<String, Class<?>> identifiersToContractMappings,
            Class<?>... contracts) {

        var contractInUse = identifiersToContractMappings.entries()
                .stream()
                .filter(entry -> Arrays.stream(contracts)
                        .anyMatch(contract -> contract.equals(entry.getValue())));

        return contractInUse.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public static Map<String, Class<?>> extractContractDefaultMapping(
            Multimap<String, Class<?>> identifiersToContractMappings) {

        return identifiersToContractMappings.entries()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public static Map<Class, Class> extractContractMapping(
            Class[] contracts,
            Map<Class<?>, Class<?>> contractMappings) {

        Map<Class, Class> adapterContracts = new HashMap<>();

        for (Class<?> contract : contracts) {
            adapterContracts.put(contract, contractMappings.get(contract));
        }

        return adapterContracts;
    }
}
