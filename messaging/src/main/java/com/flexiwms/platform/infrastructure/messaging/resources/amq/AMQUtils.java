package com.flexiwms.platform.infrastructure.messaging.resources.amq;

import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.MTLSWithUsrPwd;
import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.authentication.certificate.CertValidator;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.MessagePool;
import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.operation.DeadLetterWriter;
import com.flexiwms.platform.infrastructure.operation.OperationContextPool;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeFailure;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.ActiveMQMessageProducer;
import org.apache.activemq.ActiveMQSslConnectionFactory;
import org.apache.activemq.AsyncCallback;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.flexiwms.platform.infrastructure.utils.ThreadUtil.locked;

public class AMQUtils {

    private static final Logger log = LogManager.getLogger(AMQUtils.class);
    private static final String CREATE_MESSAGE_OPERATION = "CreateAMQMessage";
    private static final String SEND_MESSAGE_OPERATION = "SendAMQMessage";
    private static final String DEFAULT_VERSION = "1.0";
    private static final byte[] EMPTY_DATA = new byte[0];

    private static final String KEYSTORE = "keystore";
    private static final String TRUSTSTORE = "truststore";

    private AMQUtils() {
        throw new IllegalStateException("Utility class");
    }

    public static CompletableFuture<WriteResult> write(final WriteInformation writeInfo,
                                                       final AMQDefinition definition,
                                                       final Message message,
                                                       final javax.jms.Message jmsMessage,
                                                       final AtomicBoolean writeLock,
                                                       final Function<byte[], WriteResult> writeResult,
                                                       final ActiveMQMessageProducer producer) throws JMSException {

        definition.getMqHeaders().forEach(message::addMetadata);

        final var operation = new CompletableFuture<WriteResult>();

        final var messageWrapper = locked(CREATE_MESSAGE_OPERATION, writeLock,
                () -> new AMQMessageWrapper(jmsMessage));

        messageWrapper.writeBytes(message.getData());
        messageWrapper.extractHeadersFromMessage(message, writeInfo.getTraceHeaders(), writeInfo.getOperationHeaders());

        locked(SEND_MESSAGE_OPERATION, writeLock, () ->
                producer.send(messageWrapper.getMessage(), new AsyncCallback() {
                    @Override
                    public void onSuccess() {
                        operation.complete(writeResult.apply(message.getData()));
                    }

                    @Override
                    public void onException(JMSException e) {
                        operation.completeExceptionally(e);
                    }
                })
        );

        return operation;
    }

    public static Optional<Message> createMessage(javax.jms.Message jmsMessage,
                                                  ConsumeInformation consumeInfo,
                                                  JMSDefinition definition,
                                                  Supplier<ResourceProperties> resourcePropertyCreator) {

        final var messageWrapper = new AMQMessageWrapper(jmsMessage);

        try {
            final var resourceProperties = resourcePropertyCreator.get();

            var jmsTimestamp = jmsMessage.getJMSTimestamp();
            jmsTimestamp = jmsTimestamp > 0 ? jmsTimestamp : System.currentTimeMillis();

            final var timestamp = ZonedDateTime.ofInstant(
                    Instant.ofEpochMilli(jmsTimestamp), ZoneOffset.UTC);

            final var message = MessagePool
                    .getInstance()
                    .get()
                    .setName("")
                    .setData(messageWrapper.readBytes())
                    .setResourceProperties(resourceProperties)
                    .setTimestamp(timestamp)
                    .setVersion(DEFAULT_VERSION);

            messageWrapper.addHeadersIntoMessage(message,
                    consumeInfo.getTraceHeaders(),
                    consumeInfo.getOperationHeaders(),
                    definition.getStaticHeaders());

            final var partitionIdFromApplication =
                    consumeInfo.getPartitionId().apply(message.getMetadata());

            partitionIdFromApplication.ifPresent(message::setPartitionId);

            return Optional.of(message);

        } catch (final Exception ex) {
            log.error("Exception during pre-processing of AMQ msg. Will dead letter the poison message", ex);

            try {
                final var data = Optional.ofNullable(messageWrapper.readBytes()).orElse(EMPTY_DATA);

                final var deadLetterContext = new DeadLetterWriter.Context(
                        consumeInfo.getPipelineName(),
                        definition.getUri(),
                        definition.getReplayDestination()
                                .orElse(ConsumeFailure.NO_REPLAY_DESTINATION_INDICATOR),
                        ex,
                        true,
                        OperationContextPool.create()
                );

                DeadLetterWriter.writeSync(
                        deadLetterContext,
                        data,
                        Settings.getInstance().getDefaultDeadLetterSink()
                );

            } catch (final Exception e) {
                log.error("Failed to dead letter message: {}", () -> e);
            }

            return Optional.empty();
        }
    }

    public static ConnectionFactory createConnectionFactory(final JMSDefinition definition) {

        final var authentication =
                Settings.getInstance().getAuthentication(definition.getAuthId());

        final var mqDefinition = (AMQDefinition) definition;

        if (authentication instanceof BasicAuthentication basicAuthentication) {

            final var amqConnectionFactory = new ActiveMQConnectionFactory();

            amqConnectionFactory.setUserName(basicAuthentication.getUserName());
            amqConnectionFactory.setPassword(basicAuthentication.getPassword());
            amqConnectionFactory.setBrokerURL(mqDefinition.getResolvedUri());

            return amqConnectionFactory;

        } else if (authentication instanceof MTLSWithUsrPwd mtlsWithUsrPwd) {

            final var amqConnectionFactory = new ActiveMQSslConnectionFactory();

            amqConnectionFactory.setUserName(mtlsWithUsrPwd.userName());
            amqConnectionFactory.setPassword(mtlsWithUsrPwd.password());
            amqConnectionFactory.setBrokerURL(mqDefinition.getResolvedUri());

            try {
                amqConnectionFactory.setTrustStore(mtlsWithUsrPwd.trustStorePath());
                amqConnectionFactory.setTrustStorePassword(mtlsWithUsrPwd.trustStorePassword());
                amqConnectionFactory.setKeyStore(mtlsWithUsrPwd.keyStorePath());
                amqConnectionFactory.setKeyStorePassword(mtlsWithUsrPwd.keyStorePassword());
            } catch (Exception e) {
                throw new NonTransientException("Failed to set truststore or keystore.", e);
            }

            CertValidator.getInstance().register(
                    mqDefinition.getIdentifier() + "_" + KEYSTORE,
                    mtlsWithUsrPwd.keyStorePath(),
                    mtlsWithUsrPwd.keyStorePassword()
            );

            CertValidator.getInstance().register(
                    mqDefinition.getIdentifier() + "_" + TRUSTSTORE,
                    mtlsWithUsrPwd.trustStorePath(),
                    mtlsWithUsrPwd.trustStorePath()
            );

            return amqConnectionFactory;

        } else {
            throw new NonTransientException("Authentication type not supported " + authentication.getType());
        }
    }
}
