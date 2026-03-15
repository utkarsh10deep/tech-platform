package com.flexiwms.platform.infrastructure.operation;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;

public class OperationLogger {

    private static final Map<String, Map<String, String>> operationMap = new HashMap<>();

    private final Map<String, String> operationLoggerName;

    private final String operationName;

    public OperationLogger(final OperationType operationType) {
        this.operationName = operationType.name().toLowerCase();
        if (!operationMap.containsKey(operationName)) {
            operationMap.put(operationName, new HashMap<>());
        }
        operationLoggerName = operationMap.get(operationName);
    }

    public Logger getLogger(final String scheme) {
        if (!operationLoggerName.containsKey(scheme)) {
            operationLoggerName.put(
                    scheme,
                    OperationLogger.class.getName()
                            .concat(".").concat(operationName)
                            .concat(".").concat(scheme)
            );
        }

        return LogManager.getLogger(operationLoggerName.get(scheme));
    }
}
