package com.flexiwms.platform.infrastructure.messaging.resources.jms;


import com.google.common.base.Strings;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeInformation;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeResult;
import com.flexiwms.platform.infrastructure.operation.consume.ConsumeToken;
import com.flexiwms.platform.infrastructure.resources.ResourceDefinition;
import com.flexiwms.platform.infrastructure.utils.IsolationBoundaryTag;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.jms.Destination;
import javax.jms.JMSException;
import javax.jms.MessageConsumer;
import javax.jms.Session;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public abstract class JMSQueueOperations extends JMSOperations {

    private static final Logger log = LogManager.getLogger(JMSQueueOperations.class);

    @Override
    protected Destination createProduceDestination(final JMSDefinition definition) {
        try {
            log.info("Creating new queue connection for {}", definition::getIdentifier);
            return getProducerSession(definition).createQueue(definition.getDestinationName());
        } catch (final JMSException ex) {
            throw JMSExceptionHelper.getException(ex, definition.getIdentifier());
        }
    }

    @Override
    protected MessageConsumer createConsumer(final Session session,
                                             final JMSDefinition definition) {
        try {
            final var queue = session.createQueue(definition.getDestinationName());
            var selector = new JMSSelector(definition.getSelector()).getDecoded();

            final var isolationBoundaryTag = Settings.getInstance().getIsolationBoundaryTag();
            if (isolationBoundaryTag != null && isolationBoundaryTag.getValue() != null) {
                final var tagSelector = String.format("%s = '%s'",
                        isolationBoundaryTag.getKey(),
                        isolationBoundaryTag.getValue());

                if (Strings.isNullOrEmpty(selector)) {
                    selector = tagSelector;
                } else {
                    selector += " AND " + tagSelector;
                }
            }

            final var finalSelector = selector;
            log.info("Creating consumer for queue {} with selector={}",
                    definition::getDestinationName,
                    () -> finalSelector);

            return session.createConsumer(queue, finalSelector);
        } catch (final JMSException ex) {
            log.warn("Exception occurred while creating consumer {}", () -> ex);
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
