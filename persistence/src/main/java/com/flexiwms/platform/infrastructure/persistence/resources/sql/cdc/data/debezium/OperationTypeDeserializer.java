package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;

public class OperationTypeDeserializer extends JsonDeserializer<OperationType> {

    @Override
    public OperationType deserialize(JsonParser jsonParser, DeserializationContext context) throws IOException {
        String enumValue = jsonParser.getText();
        try {
            return OperationType.valueOf(enumValue);
        } catch (IllegalArgumentException e) {
            return OperationType.fallbackValue();
        }
    }
}