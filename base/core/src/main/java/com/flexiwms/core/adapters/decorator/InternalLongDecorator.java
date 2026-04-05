package com.flexiwms.core.adapters.decorator;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

public class InternalLongDecorator implements FieldDecorator<Long> {
    @Override
    public String toString(Long field, OperationContext operationContext) throws FieldDecoratorException {
        return field.toString();
    }

    @Override
    public Long fromString(String field, OperationContext operationContext) throws FieldDecoratorException {
        if (field == null || field.isEmpty()) {
            return 0L;
        }
        return Long.valueOf(field);
    }
}
