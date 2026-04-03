package com.flexiwms.core.adapters;

import com.flexiwms.core.adapters.parser.DelimitedMessageParser;
import com.flexiwms.core.adapters.parser.schema.XMLSchema;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.flexiwms.util.function.TriFunction;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

public class DelimitedDataAdapter implements DataAdapter {

    private final Map<Class<?>, XMLSchema> schemaMappings;
    private final Map<Class<?>, Class<?>> contractMappings;
    private final Map<Class<?>, Constructor<?>> constructors = new HashMap<>(1);

    private TriFunction<Object, OperationContext, Message, Message> messageAugmenter;
    private BiFunction<Object, OperationContext, Object> mapAugmenter;

    public DelimitedDataAdapter(Map<Class<?>, Class<?>> contractMappings,
                                Map<Class<?>, XMLSchema> schemaMappings) {
        this.schemaMappings = schemaMappings;
        this.contractMappings = contractMappings;
    }

    @Override
    public Message to(Object object, OperationContext operationContext) {
        var message = MessagePool.getInstance().get()
                .setId(UUIDUtil.newUUIDWithoutDashes())
                .setData(object.toString().getBytes());

        return Optional.ofNullable(this.getToAugmenter())
                .map(augmenter -> augmenter.apply(object, operationContext, message))
                .orElse(message);
    }

    @Override
    public <T> T from(Class<T> type, Message message, OperationContext operationContext) {

        var schema = Optional.ofNullable(operationContext)
                .map(OperationContext::getProperties)
                .map(map -> map.get(type.getName()))
                .map(schemaMappings::get)
                .orElseGet(() -> schemaMappings.get(type));

        Objects.requireNonNull(schema);

        var xmlMapper = new DelimitedMessageParser();
        xmlMapper.parseFromText(message, schema, operationContext);

        if (!xmlMapper.getProperties().isEmpty()) {
            operationContext.addProperties(xmlMapper.getProperties());
        }

        var implementation = contractMappings.get(type);
        if (implementation != null) {
            var deserialized = JsonHelper.getInstance()
                    .deserializeFromString(implementation, xmlMapper.getJson().toString());
            return type.cast(deserialized);
        } else {
            throw new DelimitedDataAdapterException("Unsupported type: " + type.getName());
        }
    }

    @Override
    public <T> T map(Class<T> type, Object object, OperationContext operationContext) {

        Object delimitedData;

        var contractOptional = Arrays.stream(object.getClass().getInterfaces())
                .filter(clazz -> contractMappings.get(clazz) != null)
                .findFirst();

        if (contractOptional.isPresent()) {
            var xmlSchema = schemaMappings.get(contractOptional.get());
            if (Objects.nonNull(xmlSchema)) {
                delimitedData = new DelimitedMessageParser()
                        .parseToText(object, xmlSchema, operationContext);
            } else {
                throw new DelimitedDataAdapterException(
                        "XML Schema not found for " + object.getClass().getName());
            }
        } else {
            throw new DelimitedDataAdapterException(
                    "No matching type found for " + object.getClass().getName());
        }

        return (T) Optional.ofNullable(mapAugmenter)
                .map(augmenter -> augmenter.apply(delimitedData, operationContext))
                .orElse(delimitedData);
    }

    @Override
    public <T> T createInstance(Class<T> type, OperationContext operationContext) {
        try {
            Constructor<?> constructor = this.constructors.get(type);
            if (constructor == null) {
                Class<?> instanceType = this.contractMappings.get(type);
                constructor = instanceType.getConstructor();
                this.constructors.put(type, constructor);
            }
            return (T) constructor.newInstance();
        } catch (InstantiationException ex) {
            throw new DelimitedDataAdapterException(
                    "Instance of type mapped to type=" + type.getName() + " could not be created", ex);
        } catch (InvocationTargetException ex) {
            throw new DelimitedDataAdapterException(
                    "Constructor of type mapped to type=" + type.getName() + " could not be invoked", ex);
        } catch (NoSuchMethodException ex) {
            throw new DelimitedDataAdapterException(
                    "No parameterless constructor found for type mapped to type=" + type.getName(), ex);
        } catch (IllegalAccessException ex) {
            throw new DelimitedDataAdapterException(
                    "Access violation occurred while creating instance of type=" + type.getName(), ex);
        }
    }

    @Override
    public TriFunction<Object, OperationContext, Message, Message> getToAugmenter() {
        return this.messageAugmenter;
    }

    @Override
    public DataAdapter setToAugmenter(
            TriFunction<Object, OperationContext, Message, Message> messageAugmenter) {
        this.messageAugmenter = messageAugmenter;
        return this;
    }

    @Override
    public <T> DataAdapter setMapAugmenter(
            BiFunction<T, OperationContext, T> mapAugmenter) {
        this.mapAugmenter = (obj, ctx) -> mapAugmenter.apply((T) obj, ctx);
        return this;
    }
}
