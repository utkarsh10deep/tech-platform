package com.flexiwms.core.adapters.decorator;

import com.flexiwms.platform.infrastructure.operation.OperationContext;

public interface FieldDecorator<T> {
    String toString(T field, OperationContext operationContext) throws FieldDecoratorException;
    T fromString(String field, OperationContext operationContext) throws FieldDecoratorException;
}
