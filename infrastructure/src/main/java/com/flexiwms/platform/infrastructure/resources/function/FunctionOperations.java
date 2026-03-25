package com.flexiwms.platform.infrastructure.resources.function;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class FunctionOperations implements ResourceOperations {

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {

        final var definition = (FunctionDefinition) resourceDefinition;
        try {
            final var type = Class.forName(definition.getTypeName());
            final var method = type.getDeclaredMethod(definition.getMethodName());
            return (CompletableFuture<ReadResult>) method.invoke(null);
        } catch (final ClassNotFoundException
                       | NoSuchMethodException
                       | IllegalAccessException
                       | InvocationTargetException ex) {
            throw new NonTransientException("Cannot perform the read operation", ex);
        }
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition resourceDefinition) {

        final var definition = (FunctionDefinition) resourceDefinition;
        try {
            final var type = Class.forName(definition.getTypeName());
            final var method = type.getDeclaredMethod(definition.getMethodName());
            return (CompletableFuture<ReadManyResult>) method.invoke(null);
        } catch (final ClassNotFoundException
                       | NoSuchMethodException
                       | IllegalAccessException
                       | InvocationTargetException ex) {
            throw new NonTransientException("Cannot perform the read many operation", ex);
        }
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {

        final var definition = (FunctionDefinition) resourceDefinition;
        try {
            final var type = Class.forName(definition.getTypeName());
            final var method = type.getDeclaredMethod(definition.getMethodName(), Message.class);
            return (CompletableFuture<WriteResult>) method.invoke(null, message);
        } catch (final ClassNotFoundException
                       | NoSuchMethodException
                       | IllegalAccessException
                       | InvocationTargetException ex) {
            throw new NonTransientException("Cannot perform the write operation", ex);
        }
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(final WriteInformation writeInfo,
                                                        final ResourceDefinition resourceDefinition,
                                                        final List<Message> messages) {

        final var definition = (FunctionDefinition) resourceDefinition;
        try {
            final var type = Class.forName(definition.getTypeName());
            final var method = type.getDeclaredMethod(
                    definition.getMethodName(),
                    (Class<List<Message>>) (Class<?>) List.class
            );
            return (CompletableFuture<WriteManyResult>) method.invoke(null, messages);
        } catch (final ClassNotFoundException
                       | NoSuchMethodException
                       | IllegalAccessException
                       | InvocationTargetException ex) {
            throw new NonTransientException("Cannot perform the write many operation", ex);
        }
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation consumeInfo,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consume) {

        final var definition = (FunctionDefinition) resourceDefinition;
        try {
            final var type = Class.forName(definition.getTypeName());
            final var method = type.getDeclaredMethod(
                    definition.getMethodName(),
                    (Class<Function<Message, CompletableFuture<ConsumeResult>>>) (Class<?>) Function.class
            );
            return (ConsumeToken) method.invoke(null, consume);
        } catch (final ClassNotFoundException
                       | NoSuchMethodException
                       | IllegalAccessException
                       | InvocationTargetException ex) {
            throw new NonTransientException("Cannot perform the consume operation", ex);
        }
    }
}
