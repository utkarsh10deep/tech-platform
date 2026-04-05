package com.flexiwms.core.adapters.decorator;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

public class InternalDoubleDecorator implements FieldDecorator<Double> {
    @Override
    public String toString(Double field, OperationContext operationContext) throws FieldDecoratorException {
        return field.toString();
    }

    @Override
    public Double fromString(String field, OperationContext operationContext) throws FieldDecoratorException {
        if (field == null || field.isEmpty()) {
            return 0.0;
        }
        return Double.valueOf(field);
    }
}
