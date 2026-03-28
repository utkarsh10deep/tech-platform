package com.flexiwms.platform.infrastructure.messaging.resources.jms;

import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.exceptions.TransientException;
import com.flexiwms.platform.infrastructure.function.FutureConsumer;
import com.flexiwms.platform.infrastructure.operation.DeadLetterWriter;
import com.flexiwms.platform.infrastructure.operation.OperationConstants;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.operation.ResourceOperations;
import com.flexiwms.platform.infrastructure.operation.consume.*;
import com.flexiwms.platform.infrastructure.operation.read.ReadInformation;
import com.flexiwms.platform.infrastructure.operation.read.ReadManyResult;
import com.flexiwms.platform.infrastructure.operation.read.ReadResult;
import com.flexiwms.platform.infrastructure.operation.write.*;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.sideaccess.SideAccessRegistration;
import com.flexiwms.platform.infrastructure.utils.MetricsUtil;
import com.flexiwms.platform.infrastructure.utils.ThreadUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.*;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.IntFunction;

import static com.flexiwms.platform.infrastructure.utils.ThreadUtil.locked;

public abstract class JMSOperations implements ResourceOperations {

    protected static final ConcurrentMap<JMSDefinition, ConnectionDetail> connections = new ConcurrentHashMap<>(64, 0.75f, 2);

    private static final String CREATE_MESSAGE_OPERATION = "CreateJMSMessage";
    private static final String SEND_MESSAGE_OPERATION = "SendJMSMessage";
    private static final String DEFAULT_VERSION = "1.0";
    private static final String BYTES_MESSAGE_TYPE = "bytes";
    private static final String TEXT_MESSAGE_TYPE = "text";
    private static final int BUFFER_SIZE = 1024;
    private static final int CONSUME_FAILURE_RETRY_COOL_OFF_DELAY = 10_000;
    private static final byte[] EMPTY_DATA = new byte[0];

    private static final Logger log = LogManager.getLogger(JMSOperations.class);

    private static final ConcurrentHashMap<JMSDefinition, Session> producerSessions =
            new ConcurrentHashMap<>(64, 0.75f, 2);

    private static final ConcurrentHashMap<JMSDefinition, JMSProducer> producers =
            new ConcurrentHashMap<>(64, 0.75f, 2);

    private final List<MessageConsumer> invalidMessageConsumers = new ArrayList<>();

    protected abstract ConnectionFactory createConnectionFactory(JMSDefinition definition) throws JMSException;

    protected abstract Destination createProduceDestination(final JMSDefinition definition);

    protected abstract MessageConsumer createConsumer(final Session session, final JMSDefinition definition);

    protected abstract WriteResult createWriteResult(final byte[] data);

    protected abstract ResourceProperties createResourceProperties();

    protected Connection createConnection(final JMSDefinition definition) {
        try {
            log.info("Creating new JMS connection for {}", definition::getIdentifier);

            final var connectionFactory = createConnectionFactory(definition);
            final var connection = connectionFactory.createConnection();

            if (definition.useClientId()) {
                connection.setClientID(definition.getClientId());
            } else if (!Strings.isNullOrEmpty(definition.getClientId())) {
                log.warn("Client id was provided but will not be used since the conditions are not met");
            }

            connection.setExceptionListener(e -> {
                log.warn("Exception occurred with JMS connection", e);
                cleanupConnection(definition);
            });

            connection.start();
            connections.put(definition, new ConnectionDetail(connection, new AtomicBoolean(true)));

            return connection;

        } catch (final JMSException ex) {
            log.error("Failed to create jms connection ", ex.getLinkedException());
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    protected Session createSession(final boolean transacted,
                                    final JMSDefinition definition,
                                    final Connection connection) {
        try {
            log.info("Creating new JMS session for {}", definition::getIdentifier);
            final var ackMode = transacted ? Session.SESSION_TRANSACTED : Session.CLIENT_ACKNOWLEDGE;
            return connection.createSession(transacted, ackMode);
        } catch (final JMSException ex) {
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    protected Session getProducerSession(final JMSDefinition definition) {
        return producerSessions.computeIfAbsent(definition,
                def -> createSession(false, definition, createConnection(definition)));
    }

    public JMSProducer getProducer(final JMSDefinition definition) {
        return getOrCreateProducer(definition, true);
    }

    public JMSProducer getProducerWithoutDeliveryDelay(final JMSDefinition definition) {
        return getOrCreateProducer(definition, false);
    }

    private JMSProducer getOrCreateProducer(final JMSDefinition definition,
                                            final boolean withDeliveryDelay) {

        return producers.computeIfAbsent(definition, def -> {
            try {
                log.info("Creating new JMS producer for {}", def::getIdentifier);

                final var producer = getProducerSession(definition)
                        .createProducer(createProduceDestination(definition));

                if (withDeliveryDelay) {
                    producer.setDeliveryDelay(definition.getDeliveryDelay());
                }

                return new JMSProducer(producer);

            } catch (final JMSException ex) {
                log.error("Failed to create jms producer ", ex.getLinkedException());
                throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
            }
        });
    }

    @Override
    public CompletableFuture<ReadResult> read(final ReadInformation readInfo,
                                              final ResourceDefinition resourceDefinition) {
        throw new UnsupportedOperationException();
    }

    public javax.jms.Message createWriteMessage(final JMSDefinition definition,
                                                final Session session) throws JMSException {

        return switch (definition.getMessageType()) {
            case TEXT_MESSAGE_TYPE -> session.createTextMessage();
            case BYTES_MESSAGE_TYPE -> session.createBytesMessage();
            default -> throw new NonTransientException("Unknown message type " + definition.getMessageType());
        };
    }

    @Override
    public CompletableFuture<ReadManyResult> readMany(final ReadInformation readInfo,
                                                      final ResourceDefinition definition) {
        throw new UnsupportedOperationException();
    }

    @Override
    public CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                final ResourceDefinition resourceDefinition,
                                                final Message message) {

        final var definition = (JMSDefinition) resourceDefinition;

        try {
            final var operation = new CompletableFuture<WriteResult>();
            final var session = getProducerSession(definition);
            final var producer = getProducer(definition);

            final var messageWrapper = locked(CREATE_MESSAGE_OPERATION, producer.getSync(),
                    () -> new JMSMessageWrapper(createWriteMessage(definition, session)));

            messageWrapper.writeBytes(message.getData());
            messageWrapper.extractHeadersFromMessage(message,
                    writeInfo.getTraceHeaders(),
                    writeInfo.getOperationHeaders());

            locked(SEND_MESSAGE_OPERATION, producer.getSync(), () ->
                    producer.getMessageProducer()
                            .send(messageWrapper.getMessage(), new CompletionListener() {
                                @Override
                                public void onCompletion(javax.jms.Message completedMessage) {
                                    operation.complete(createWriteResult(message.getData()));
                                }

                                @Override
                                public void onException(javax.jms.Message attemptedMessage, Exception e) {
                                    operation.completeExceptionally(e);
                                }
                            }));

            return operation;

        } catch (final JMSException ex) {
            log.error("Exception happened during write", ex);
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(final WriteInformation writeInfo,
                                                        final ResourceDefinition resourceDefinition,
                                                        final List<Message> messages) {

        final var definition = (JMSDefinition) resourceDefinition;

        final List<WriteManyResultItem> failedResults =
                Collections.synchronizedList(new ArrayList<>());

        final List<WriteManyResultItem> successResults =
                Collections.synchronizedList(new ArrayList<>());

        return CompletableFuture.allOf(
                messages.stream()
                        .map(msg -> write(writeInfo, definition, msg)
                                .whenComplete((result, ex) -> {
                                    if (ex == null) {
                                        successResults.add(new WriteManyResultItem(result, null));
                                    } else {
                                        failedResults.add(new WriteManyResultItem(null, (Exception) ex));
                                    }
                                }))
                        .toArray((IntFunction<CompletableFuture<?>[]>) CompletableFuture[]::new)
        ).whenComplete((v, ex) -> {
            if (ex == null) {
                log.debug("Completed all individual writes");
            } else {
                log.error("Exception happened during writeMany", ex);
            }
        }).thenApply(v -> new WriteManyResult(failedResults, successResults));
    }

    protected Optional<Message> createMessage(final javax.jms.Message jmsMessage,
                                              final ConsumeInformation consumeInfo,
                                              final JMSDefinition definition) {

        final var messageWrapper = new JMSMessageWrapper(jmsMessage);

        try {
            final var resourceProperties = createResourceProperties();
            final var jmsTimestamp = jmsMessage.getJMSTimestamp();
            final var timestamp = ZonedDateTime.ofInstant(
                    Instant.ofEpochMilli(jmsTimestamp > 0 ? jmsTimestamp : System.currentTimeMillis()),
                    ZoneOffset.UTC
            );

            final var message = MessagePool.getInstance()
                    .get()
                    .setName("")
                    .setData(messageWrapper.readBytes())
                    .setResourceProperties(resourceProperties)
                    .setTimestamp(timestamp);

            messageWrapper.addHeadersIntoMessage(message,
                    consumeInfo.getTraceHeaders(),
                    consumeInfo.getOperationHeaders(),
                    definition.getStaticHeaders());

            final var partitionIdFromApplication =
                    consumeInfo.getPartitionId().apply(message.getMetadata());

            partitionIdFromApplication.ifPresent(message::setPartitionId);

            return Optional.of(message);

        } catch (final Exception ex) {
            log.error("Exception happened during pre-processing. Will dead letter the poison message", ex);

            MetricsUtil.createAndIncrementCounterMetric(
                    OperationConstants.PREPROCESSING_FAILURE,
                    OperationConstants.OPERATION_FAILURE,
                    consumeInfo.getPipelineName());

            try {
                final var data = Optional.ofNullable(messageWrapper.readBytes()).orElse(EMPTY_DATA);

                final var deadLetterContext = new DeadLetterWriter.Context(
                        consumeInfo.getPipelineName(),
                        definition.getUri(),
                        definition.getReplayDestination()
                                .orElse(ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR),
                        ex,
                        true,
                        OperationContextPool.create());

                DeadLetterWriter.writeSync(deadLetterContext,
                        data,
                        Settings.getInstance().getDefaultDeadLetterSink());

            } catch (final Exception e) {
                log.error("Failed to dead letter message", e);
            }

            return Optional.empty();
        }
    }

    private Optional<Message> getMessage(final ConsumeInformation consumeInfo,
                                         final JMSDefinition definition,
                                         final Session session,
                                         final AtomicReference<MessageConsumer> messageConsumer) {

        try {
            if (messageConsumer.get() == null) {
                messageConsumer.set(createConsumer(session, definition));
            }

            final var jmsMessage = messageConsumer.get().receive(definition.getPollDelay());

            if (jmsMessage == null) {
                return Optional.empty();
            }

            return createMessage(jmsMessage, consumeInfo, definition);

        } catch (final JMSException ex) {
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation consumeInfo,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final JMSDefinition definition = (JMSDefinition) resourceDefinition;

        log.info("Consuming from {} using JMS", definition::getIdentifier);

        final var connection = createConnection(definition);
        final var session = new AtomicReference<>(createSession(true, definition, connection));
        final var messageConsumer = new AtomicReference<MessageConsumer>();
        final var isCancelled = new AtomicBoolean(false);

        final var checkpointHelper = new CheckpointHelper(forced -> {
            try {
                log.trace("Committing all consumed messages forced={}", () -> forced);
                session.get().commit();
            } catch (final JMSException ex) {
                throw JMSExceptionHelper.getException(ex);
            }
        });

        final FutureConsumer<Message> complete = msg -> {
            checkpointHelper.complete(msg);
            msg.dispose();
            return CompletableFuture.completedFuture(true);
        };

        final var consumeToken = new ConsumeToken(checkpointHelper::checkpoint,
                () -> isCancelled.set(true),
                complete);

        final var coordinator = new ConsumeCoordinator
                .ConsumeCoordinatorBuilder(consumer)
                .withOnConsume((msg, forced) -> {
                    if (forced || definition.getCompletionBehavior() == CompletionBehavior.AUTO) {
                        return consumeToken.complete(msg);
                    } else {
                        return CompletableFuture.completedFuture(true);
                    }
                })
                .withOnCancel(consumeToken::cancel)
                .withBufferSize(BUFFER_SIZE)
                .withProcessAsync(definition.consumeAsync())
                .withArchivalEnabled(definition.isArchivalEnabled())
                .withMultiProducer(false)
                .withThreadName(consumeInfo.getPipelineName())
                .withPipelineName(consumeInfo.getPipelineName())
                .build();

        final var consumeThread = new Thread(() -> {
            SideAccessRegistration.register(consumeInfo.getPipelineName(), consumer);

            var lastCommittedAt = System.currentTimeMillis();

            while (!isCancelled.get()) {

                if (Settings.getInstance().isShutdownInitiated()) {
                    consumeToken.cancel();
                    break;
                }

                try {
                    checkpointHelper
                            .add(() -> getMessage(consumeInfo, definition, session.get(), messageConsumer))
                            .ifPresent(coordinator::publish);

                    final var now = System.currentTimeMillis();
                    final var sinceLastCommit = now - lastCommittedAt;

                    if (definition.getCheckpointBehavior() == CheckpointBehavior.AUTO &&
                            sinceLastCommit >= definition.getCheckpointFrequency()) {

                        checkpointHelper.checkpoint();
                        lastCommittedAt = System.currentTimeMillis();
                    }

                } catch (final TransientException ex) {
                    log.error("Exception while consuming from {}, Exception is transient, will continue to retry",
                            definition.getIdentifier(), ex);

                    Optional.ofNullable(messageConsumer.get()).ifPresent(jmsConsumer -> {
                        try {
                            jmsConsumer.close();
                        } catch (JMSException e) {
                            log.error("Unable to close jms message consumer. Retaining reference to message consumer and moving on");
                            invalidMessageConsumers.add(jmsConsumer);
                        }

                    });
                    invalidMessageConsumers.removeIf(this::closeMessageConsumer);
                    messageConsumer.set(null);
                    if (!isInvalidConnection(definition)) {
                        var validConnection = recreateConnection(definition, isCancelled);
                        if (validConnection == null) {
                            break;
                        }
                        session.set(createSession(true, definition, validConnection));
                    }
                    ThreadUtil.sleepCurrentThread(CONSUME_FAILURE_RETRY_COOL_OFF_DELAY);
                } catch (final Exception ex) {
                    log.error("Exception while consuming from {}. Aborting", definition.getIdentifier(), ex);
                    MetricsUtil.createAndIncrementCounterMetric(OperationConstants.PIPELINE_ABORTED_FAILURE,
                            OperationConstants.OPERATION_FAILURE, consumeInfo.getPipelineName());
                    break;
                }
            }
            log.warn("Consume cancelled for operation ={}", definition::getIdentifier);
            SideAccessRegistration.deregister(consumeInfo.getPipelineName());
            try {
                connection.close();
            } catch (final JMSException ex) {
                throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
            }
            coordinator.dispose();
        });
        consumeThread.setName(String.format("Consume|%s", definition.getIdentifier()));
        consumeThread.setDaemon(true);
        consumeThread.start();
        return consumeToken;
    }
    private boolean isInvalidConnection(JMSDefinition definition) {
        return !JMSOperations.connections.get(definition).isAlive().get();
    }

    boolean closeMessageConsumer(MessageConsumer messageConsumer) {
        try {
            messageConsumer.close();
            return true;
        } catch (JMSException e) {
            return false;
        }
    }

    //This retruns JMS Connection object
    private Connection recreateConnection(JMSDefinition definition, AtomicBoolean isCancelled) {
        while(!isCancelled.get()) {
            try {
                return createConnection(definition);
            } catch (TransientException ex) {
                log.warn("Failed to create a valid connection, will keep on retrying {}", () -> ex);
                ThreadUtil.sleepCurrentThread(CONSUME_FAILURE_RETRY_COOL_OFF_DELAY);
            }
        }
        return null;
    }

    private void cleanupConnection(JMSDefinition definition) {
        JMSOperations.connections.computeIfPresent(definition, (def, connectionDetail) -> {
            try {
                connectionDetail.getConnection().close();
            } catch (JMSException e) {
                log.error("Failed to close connection", e);
            }
            connectionDetail.setAlive(new AtomicBoolean(false));
            producerSessions.remove(definition);
            producers.remove(definition);
            return connectionDetail;
        });
    }
}