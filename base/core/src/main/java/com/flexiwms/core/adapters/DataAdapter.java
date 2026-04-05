package com.flexiwms.core.adapters;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.util.function.TriFunction;

import java.util.function.BiFunction;

public interface DataAdapter {

    // Converts data into the form needed by the Sink
    Message to(Object data, OperationContext context);

    // Converts data incoming from the Source into its POJO representation
    <T> T from(Class<T> type, Message message, OperationContext context);

    // Casts the data object to the contract data type; Used with the handle() step
    <T> T map(Class<T> type, Object data, OperationContext context);

    <T> T createInstance(Class<T> type, OperationContext context);

    TriFunction<Object, OperationContext, Message, Message> getToAugmenter();

    DataAdapter setToAugmenter(
            TriFunction<Object, OperationContext, Message, Message> messageAugmenter
    );

    // Function to apply any service specific augmentation on the handled object
    <T> DataAdapter setMapAugmenter(
            BiFunction<T, OperationContext, T> augmenter
    );
}
