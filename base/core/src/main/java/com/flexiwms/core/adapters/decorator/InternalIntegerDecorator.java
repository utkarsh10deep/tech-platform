package com.flexiwms.core.adapters.decorator;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

public class InternalIntegerDecorator implements FieldDecorator<Integer> {
    @Override
    public String toString(Integer field, OperationContext operationContext) throws FieldDecoratorException {
        return field.toString();
    }

    @Override
    public Integer fromString(String field, OperationContext operationContext) throws FieldDecoratorException {
        if (field == null || field.isEmpty()) {
            return 0;
        }
        return Integer.valueOf(field);
    }
}
