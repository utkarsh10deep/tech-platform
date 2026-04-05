package com.flexiwms.core.adapters;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.flexiwms.util.function.TriFunction;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

public class JsonDataAdapter implements DataAdapter {

    private static final Logger log = LogManager.getLogger(JsonDataAdapter.class);

    private final Map<Class<?>, Constructor<?>> constructors = new HashMap<>(1);
    private final Map<Class<?>, Class<?>> contractMappings;
    private TriFunction<Object, OperationContext, Message, Message> messageAugmenter;
    private BiFunction<Object, OperationContext, Object> mapAugmenter;

    public JsonDataAdapter(Map<Class<?>, Class<?>> contractMappings) {
        this.contractMappings = contractMappings;
    }

    @Override
    public Message to(Object data, OperationContext context) {
        byte[] payload = JsonHelper.getInstance().serializeToBytes(data);
        log.debug("Serialized payload {}", () -> new String(payload));
        final var message = MessagePool.getInstance().get()
                .setData(payload)
                .setId(UUIDUtil.newUUIDWithoutDashes());
        return Optional.ofNullable(getToAugmenter())
                .map(augmenter -> augmenter.apply(data, context, message))
                .orElse(message);
    }

    @Override
    public <T> T from(Class<T> type, Message message, OperationContext context) {
        Class<? extends T> implementation = (Class<? extends T>) contractMappings.get(type);
        log.debug("Deserialized payload {}, contract={}, implementation={}",
                () -> new String(message.getData()), type::getSimpleName, implementation::getSimpleName);
        return JsonHelper.getInstance().deserializeFromBytes(implementation, message.getData());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T map(Class<T> type, Object data, OperationContext context) {
        final T implementationClass;

        if (type.isAssignableFrom(data.getClass()) && getContractMappings().get(type) == data.getClass()) {
            implementationClass = type.cast(data);
        } else {
            Class<?> typeToCast = getContractMappings().keySet().stream()
                    .filter(c -> c.isInstance(data))
                    .findFirst()
                    .orElse(type);
            final var implClass = getContractMappings().get(typeToCast);
            byte[] bytesOfData = JsonHelper.getInstance().serializeToBytes(data);
            implementationClass = (T) JsonHelper.getInstance().deserializeFromBytes(implClass, bytesOfData);
        }

        return (T) Optional.ofNullable(mapAugmenter)
                .map(augmenter -> augmenter.apply(implementationClass, context))
                .orElse(implementationClass);
    }

    @Override
    public <T> T createInstance(final Class<T> type, final OperationContext context) {
        try {
            var constructor = constructors.get(type);
            if (constructor == null) {
                final var instanceType = getContractMappings().get(type);
                constructor = instanceType.getConstructor();
                constructors.put(type, constructor);
            }
            return (T) constructor.newInstance();
        } catch (final InstantiationException ex) {
            throw new NonTransientException("Instance of type mapped to type=" + type.getName() + " could not be created", ex);
        } catch (final InvocationTargetException ex) {
            throw new NonTransientException("Constructor of type mapped to type=" + type.getName() + " could not be invoked", ex);
        } catch (final NoSuchMethodException ex) {
            throw new NonTransientException("No parameterless constructor found for type mapped to type=" + type.getName(), ex);
        } catch (final IllegalAccessException ex) {
            throw new NonTransientException("Access violation occurred while creating instance of type=" + type.getName(), ex);
        }
    }

    @Override
    public TriFunction<Object, OperationContext, Message, Message> getToAugmenter() {
        return messageAugmenter;
    }

    @Override
    public DataAdapter setToAugmenter(TriFunction<Object, OperationContext, Message, Message> messageAugmenter) {
        this.messageAugmenter = messageAugmenter;
        return this;
    }

    @Override
    public <T> DataAdapter setMapAugmenter(BiFunction<T, OperationContext, T> augmenter) {
        this.mapAugmenter = (t, operationContext) -> augmenter.apply((T) t, operationContext);
        return this;
    }

    public Map<Class<?>, Class<?>> getContractMappings() {
        return contractMappings;
    }
}
