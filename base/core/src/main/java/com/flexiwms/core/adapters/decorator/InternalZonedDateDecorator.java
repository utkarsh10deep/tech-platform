package com.flexiwms.core.adapters.decorator;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

public class InternalZonedDateDecorator implements FieldDecorator<ZonedDateTime> {
    private static final String DATE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

    @Override
    public String toString(ZonedDateTime field, OperationContext operationContext) throws FieldDecoratorException {
        var formatter = java.time.format.DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);
        return field.format(formatter);
    }

    @Override
    public ZonedDateTime fromString(String field, OperationContext operationContext) throws FieldDecoratorException {
        try {
            return ZonedDateTime.parse(field);
        } catch (DateTimeParseException ex) {
            throw new FieldDecoratorException("Failed to parse ZonedDateTime from string: " + field, ex);
        }
    }
}
