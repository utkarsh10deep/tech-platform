package com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub;

import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import com.flexiwms.platform.infrastructure.messaging.resources.amq.AMQUtils;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSConnectHelper;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSExceptionHelper;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSResourceProperties;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSTopicOperations;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSWriteResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteInformation;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResult;
import com.flexiwms.platform.infrastructure.operation.write.WriteManyResultItem;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.activemq.ActiveMQMessageProducer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;

public class AMQPubSubOperations extends JMSTopicOperations {

    private static final Logger log = LogManager.getLogger(AMQPubSubOperations.class);

    @Override
    protected ConnectionFactory createConnectionFactory(final JMSDefinition definition) throws JMSException {
        return AMQUtils.createConnectionFactory(definition);
    }

    @Override
    protected WriteResult createWriteResult(final byte[] data) {
        return new JMSWriteResult(data);
    }

    @Override
    protected ResourceProperties createResourceProperties() {
        return new JMSResourceProperties();
    }

    @Override
    public CompletableFuture<WriteResult> write(
            final WriteInformation writeInfo,
            final ResourceDefinition resourceDefinition,
            final Message message) {

        final var definition = (AMQPubSubDefinition) resourceDefinition;
        final var session = getProducerSession(definition);

        try {
            final var jmsMessage = createWriteMessage(definition, session);
            final var jmsProducer = getProducerWithoutDeliveryDelay(definition);

            return AMQUtils.write(
                    writeInfo,
                    definition,
                    message,
                    jmsMessage,
                    jmsProducer.getSync(),
                    this::createWriteResult,
                    (ActiveMQMessageProducer) jmsProducer.getMessageProducer()
            );

        } catch (JMSException ex) {
            log.error("Exception happened during write", ex);
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    @Override
    public CompletableFuture<WriteManyResult> writeMany(
            final WriteInformation writeInfo,
            final ResourceDefinition resourceDefinition,
            final List<Message> messages) {

        final var definition = (JMSDefinition) resourceDefinition;

        List<WriteManyResultItem> failedResults =
                Collections.synchronizedList(new ArrayList<>());

        List<WriteManyResultItem> successResults =
                Collections.synchronizedList(new ArrayList<>());

        return CompletableFuture.allOf(
                messages.stream().map(message ->
                        write(writeInfo, definition, message)
                                .whenComplete((WriteResult result, Throwable ex) -> {
                                    if (ex == null) {
                                        successResults.add(
                                                new WriteManyResultItem(result, null)
                                        );
                                    } else {
                                        failedResults.add(
                                                new WriteManyResultItem(result, (Exception) ex)
                                        );
                                    }
                                })
                ).toArray((IntFunction<CompletableFuture<?>[]>) value ->
                        new CompletableFuture[messages.size()])
        ).whenComplete((Void r, Throwable ex) -> {
            if (ex == null) {
                log.debug("Completed all individual writes");
            } else {
                log.error("Exception happened during writeMany", ex);
            }
        }).thenApply(Void ->
                new WriteManyResult(failedResults, successResults)
        );
    }

    @Override
    protected Optional<Message> createMessage(
            javax.jms.Message jmsMessage,
            ConsumeInformation consumeInfo,
            JMSDefinition definition) {

        return AMQUtils.createMessage(
                jmsMessage,
                consumeInfo,
                definition,
                this::createResourceProperties
        );
    }
}
