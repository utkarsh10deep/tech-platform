package com.flexiwms.core.adapters;


import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.flexiwms.util.function.TriFunction;

import java.util.Map;
import java.util.Optional;

public class JsonAdapterWithHeartbeat extends JsonDataAdapter {

    private static final String HEARTBEAT_KEY = "heartbeatInd";
    private static final String HEARTBEAT_VAL = "Y";
    private static final String HEARTBEAT_PAYLOAD = "{}";

    public JsonAdapterWithHeartbeat(Map<Class<?>, Class<?>> contractMappings) {
        super(contractMappings);
    }

    @Override
    public <T> T from(Class<T> type, Message message, OperationContext context) {
        if (isHeartBeatMessage(context)) {
            return super.createInstance(type, context);
        } else {
            return super.from(type, message, context);
        }
    }

    private boolean isHeartBeatMessage(OperationContext context) {
        return context.getProperties().containsKey(HEARTBEAT_KEY)
                && (Boolean) context.getProperty(HEARTBEAT_KEY);
    }

    @Override
    public Message to(Object data, OperationContext context) {
        if (isHeartBeatMessage(context)) {
            final var message = prepareHeartBeatMessage();
            return Optional.ofNullable(getToAugmenter())
                    .map((TriFunction<Object, OperationContext, Message, Message> augmenter) ->
                            augmenter.apply(data, context, message))
                    .orElse(message);
        } else {
            return super.to(data, context);
        }
    }

    private Message prepareHeartBeatMessage() {
        return MessagePool.getInstance().get()
                .setData(HEARTBEAT_PAYLOAD.getBytes())
                .setId(UUIDUtil.newUUIDWithoutDashes())
                .addMetadata(HEARTBEAT_KEY, HEARTBEAT_VAL);
    }
}
