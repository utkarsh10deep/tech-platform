package com.flexiwms.core.adapters;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.utils.JsonHelper;
import com.flexiwms.platform.infrastructure.utils.UUIDUtil;
import com.flexiwms.util.function.TriFunction;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Marshaller;
import javax.xml.bind.Unmarshaller;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

public class XMLDataAdapter implements DataAdapter {

    private final Map<Class<?>, Class<?>> contractMappings;
    private TriFunction<Object, OperationContext, Message, Message> messageAugmenter;
    private BiFunction<Object, OperationContext, Object> mapAugmenter;

    public XMLDataAdapter(Map<Class<?>, Class<?>> contractMappings) {
        this.contractMappings = contractMappings;
    }

    @Override
    public Message to(Object handled, OperationContext operationContext) {
        try {
            var outputStream = new ByteArrayOutputStream();
            var marshaller = JAXBContext.newInstance(handled.getClass()).createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
            marshaller.marshal(handled, outputStream);

            Message message = MessagePool.getInstance().get()
                    .setData(outputStream.toByteArray())
                    .setId(UUIDUtil.newUUIDWithoutDashes());

            return Optional.ofNullable(this.getToAugmenter())
                    .map(augmenter -> augmenter.apply(handled, operationContext, message))
                    .orElse(message);

        } catch (JAXBException e) {
            throw new XMLDataAdapterException(e);
        }
    }

    @Override
    public <T> T from(Class<T> type, Message message, OperationContext operationContext) {
        try {
            InputStream is = new ByteArrayInputStream(message.getData());
            Unmarshaller unmarshaller = JAXBContext.newInstance(type).createUnmarshaller();
            return (T) unmarshaller.unmarshal(is);
        } catch (Exception ex) {
            throw new XMLDataAdapterException(ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T map(Class<T> type, Object data, OperationContext operationContext) {
        Object implementationClass;

        if (type.isAssignableFrom(data.getClass()) && contractMappings.get(type) == data.getClass()) {
            implementationClass = type.cast(data);
        } else {
            var typeToCast = contractMappings.keySet().stream()
                    .filter(clazz -> clazz.isInstance(data))
                    .findFirst()
                    .orElse(type);

            var implClass = contractMappings.get(typeToCast);
            byte[] bytesOfData = JsonHelper.getInstance().serializeToBytes(data);
            implementationClass = JsonHelper.getInstance().deserializeFromBytes(implClass, bytesOfData);
        }

        return (T) Optional.ofNullable(this.mapAugmenter)
                .map(augmenter -> augmenter.apply(implementationClass, operationContext))
                .orElse(implementationClass);
    }

    @Override
    public <T> T createInstance(Class<T> type, OperationContext operationContext) {
        throw new XMLDataAdapterException("Not used at the moment");
    }

    @Override
    public TriFunction<Object, OperationContext, Message, Message> getToAugmenter() {
        return this.messageAugmenter;
    }

    @Override
    public DataAdapter setToAugmenter(TriFunction<Object, OperationContext, Message, Message> triFunction) {
        this.messageAugmenter = triFunction;
        return this;
    }

    @Override
    public <T> DataAdapter setMapAugmenter(BiFunction<T, OperationContext, T> augmenter) {
        this.mapAugmenter = (object, operationContext) ->
                augmenter.apply((T) object, operationContext);
        return this;
    }
}
