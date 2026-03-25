package com.flexiwms.platform.infrastructure.resources.composite;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.function.FutureConsumer;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.CompletionBehavior;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeCoordinator;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ConsumableResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.resources.ResourceRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class CompositeResourceOperations implements ResourceOperations {

    private static final Logger log = LogManager.getLogger(CompositeResourceOperations.class);

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {
        throw new NonTransientException(
                new UnsupportedOperationException("Operation is not supported for this resource"));
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {

        final var compositeDefinition = (CompositeResourceDefinition) resourceDefinition;
        final var firstResourceDefinition = compositeDefinition.getDefinitions().get(0);
        final var operations = getOperations(firstResourceDefinition);

        log.warn("Attempted write to a composite resource. Only the first resource from the list will be written to.");
        return operations.write(writeInfo, firstResourceDefinition, message);
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation consumeInformation,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var compositeDefinition = (CompositeResourceDefinition) resourceDefinition;
        final var consumeTokens = new ArrayList<ConsumeToken>();
        final var operationId = "Composite-" + compositeDefinition.getIdentifier() + "-Consume";
        final var runningOperations = new ConcurrentHashMap<Message, ConsumeTokenWrapper>();

        final var definitions =
                compositeDefinition.getDefinitions()
                        .stream()
                        .map(def -> (ConsumableResourceDefinition) def)
                        .toList();

        final var consumeAsync =
                definitions.stream()
                        .map(ConsumableResourceDefinition::consumeAsync)
                        .reduce(false, (first, second) -> first || second);

        final FutureConsumer<Message> complete =
                message -> runningOperations.remove(message).getToken().complete(message);

        final var compositeConsumeToken = new CompositeConsumeToken(consumeTokens, complete);

        final var coordinator =
                new ConsumeCoordinator.ConsumeCoordinatorBuilder(consumer)
                        .withOnConsume((message, forced) -> {
                            if (forced || compositeDefinition.getCompletionBehavior() == CompletionBehavior.AUTO) {
                                return compositeConsumeToken.complete(message);
                            } else {
                                return CompletableFuture.completedFuture(true);
                            }
                        })
                        .withOnCancel(compositeConsumeToken::cancel)
                        .withProcessAsync(consumeAsync)
                        .withMultiProducer(true)
                        .withThreadName(operationId)
                        .withPipelineName(consumeInformation.getPipelineName())
                        .build();

        final BiConsumer<Message, ConsumeTokenWrapper> internalConsumer =
                (message, token) -> {
                    runningOperations.put(message, token);
                    coordinator.publish(message);
                };

        definitions.forEach(def -> {
            final var operations = getOperations(def);
            def.setConsumeAsync(false);
            def.setCompletionBehavior(CompletionBehavior.MANUAL);

            final var wrapper = new ConsumeTokenWrapper(internalConsumer);
            final var token = operations.consume(consumeInformation, def, wrapper::consume);

            wrapper.setToken(token);
            consumeTokens.add(token);
        });

        return compositeConsumeToken;
    }

    private ResourceOperations getOperations(final ResourceDefinition def) {
        return ResourceRegistry
                .getOperations(def.getClass())
                .orElseThrow(() ->
                        new UnsupportedOperationException(
                                String.format("Operations are not implemented for resource %s",
                                        def.getClass().getName())));
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(final WriteInformation writeInfo,
                                                        final ResourceDefinition definition,
                                                        final List<Message> messages) {
        throw new UnsupportedOperationException();
    }

    private static class ConsumeTokenWrapper {

        private final BiConsumer<Message, ConsumeTokenWrapper> consumer;
        private final CompletableFuture<Boolean> setupComplete = new CompletableFuture<>();
        private ConsumeToken token;

        ConsumeTokenWrapper(final BiConsumer<Message, ConsumeTokenWrapper> consumer) {
            this.consumer = consumer;
        }

        public ConsumeToken getToken() {
            return token;
        }

        public ConsumeTokenWrapper setToken(final ConsumeToken token) {
            this.token = token;
            setupComplete.complete(true);
            CompositeResourceOperations.log.info("Wrapper is fully setup");
            return this;
        }

        public CompletableFuture<ConsumeResult> consume(final Message message) {
            return setupComplete.thenApply(ignored -> {
                consumer.accept(message, this);
                return ConsumeResult.EMPTY;
            });
        }
    }

    private static class CompositeConsumeToken extends ConsumeToken {

        public CompositeConsumeToken(final List<ConsumeToken> consumeTokens,
                                     final FutureConsumer<Message> complete) {
            super(
                    () -> consumeTokens.forEach(ConsumeToken::checkpoint),
                    () -> consumeTokens.forEach(ConsumeToken::cancel),
                    complete
            );
        }
    }
}
