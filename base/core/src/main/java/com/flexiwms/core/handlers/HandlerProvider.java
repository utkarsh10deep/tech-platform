package com.flexiwms.core.handlers;

import com.flexiwms.core.adapters.DataAdapterFactoryStore;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.util.function.TriFunction;

import java.util.Optional;

public class HandlerProvider {

    private HandlerProvider() {
        throw new IllegalStateException("Utility class");
    }

    private static TriFunction<Object, OperationContext, Message, Message> projectionAugmenter =
            (Object object, OperationContext context, Message message) -> {
                Optional<String> partitionIdFromSource =
                        Optional.ofNullable(context.getProperty(Handler.MESSAGE_PARTITION_ID));
                partitionIdFromSource.ifPresent(message::setPartitionId);
                return message;
            };

    public static Handler<?, ?> createProjectionHandler(Class<?> type, HandlerSettings settings) { // TODO : Remove usage of generics
        return new Handler<>(
                settings.getSource(),
                settings.getSink(),
                type,
                type,
                DataAdapterFactoryStore.get(settings.getSourceAdapter()).createDataAdapter(type),
                DataAdapterFactoryStore.get(settings.getSinkAdapter()).createDataAdapter(type)
                        .setToAugmenter(projectionAugmenter)
        );
    }
}
