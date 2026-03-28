package com.flexiwms.platform.infrastructure.messaging.resources.jms;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.Destination;
import javax.jms.JMSException;
import javax.jms.MessageConsumer;
import javax.jms.Session;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class JMSTopicOperations extends JMSOperations {

    private static final Logger log = LogManager.getLogger(JMSTopicOperations.class);

    @Override
    protected Destination createProduceDestination(final JMSDefinition definition) {
        try {
            log.info("Creating new topic connection for {}", definition::getIdentifier);
            return getProducerSession(definition).createTopic(definition.getDestinationName());
        } catch (final JMSException ex) {
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    @Override
    protected MessageConsumer createConsumer(final Session session,
                                             final JMSDefinition definition) {
        try {
            final var topicDefinition = (JMSTopicDefinition) definition;
            final var topic = session.createTopic(topicDefinition.getDestinationName());
            final var isShared = topicDefinition.isShared();
            final var isDurable = topicDefinition.isDurable();

            final var isolationBoundaryTag = Settings.getInstance().getIsolationBoundaryTag();
            var subscriberName = topicDefinition.getSubscriberName();

            if (isolationBoundaryTag != null && isolationBoundaryTag.getValue() != null) {
                if (Strings.isNullOrEmpty(subscriberName)) {
                    subscriberName = isolationBoundaryTag.getValue();
                } else {
                    subscriberName += "-" + isolationBoundaryTag.getValue();
                }
            }

            final var selector = new JMSSelector(definition.getSelector()).getDecoded();
            final var finalSubscriber = subscriberName;

            log.info("Creating consumer for topic {} with selector={} and subscriber={}",
                    definition::getDestinationName,
                    () -> selector,
                    () -> finalSubscriber);

            if (!isShared && !isDurable) {
                if (!Strings.isNullOrEmpty(subscriberName)) {
                    log.warn("Subscriber name {} was provided for a non-shared and non-durable subscription to topic {}. " +
                                    "The subscriber name will be ignored",
                            topicDefinition::getSubscriberName,
                            topicDefinition::getDestinationName);
                }
                return session.createConsumer(topic, selector);
            }

            if (Strings.isNullOrEmpty(subscriberName)) {
                throw new NonTransientException(
                        "Subscriber name is mandatory for topic subscription if it is durable, shared or both");
            }

            if (!topicDefinition.isShared()) {
                return session.createDurableSubscriber(topic, subscriberName, selector, false);
            } else if (!topicDefinition.isDurable()) {
                return session.createSharedConsumer(topic, subscriberName, selector);
            } else {
                return session.createSharedDurableConsumer(topic, subscriberName, selector);
            }

        } catch (final JMSException ex) {
            log.warn("Exception occurred while creating consumer {}", () -> ex);
            log.warn("Linked Exception {}", () -> ex.getLinkedException());
            throw JMSExceptionHelper.getException(ex);
        }
    }

    @Override
    public ConsumeToken consume(final ConsumeInformation information,
                                final ResourceDefinition resourceDefinition,
                                final Function<Message, CompletableFuture<ConsumeResult>> consumer) {

        final var definition = (JMSDefinition) resourceDefinition;
        return super.consume(information, definition, consumer);
    }
}
