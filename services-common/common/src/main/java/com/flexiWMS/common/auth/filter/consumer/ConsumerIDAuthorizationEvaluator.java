package com.flexiwms.common.auth.filter.consumer;

import com.flexiwms.platform.api.filters.authorization.AuthorizationEvaluator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.container.ContainerRequestContext;

import static com.flexiwms.common.auth.filter.consumer.ConsumerIDAuthorizationFilter.CONSUMER_ID_HEADER;

public class ConsumerIDAuthorizationEvaluator implements AuthorizationEvaluator {

    private static final Logger log = LogManager.getLogger(ConsumerIDAuthorizationEvaluator.class);

    private final ConsumerIDAuthorizationContext authorizationContext;

    public ConsumerIDAuthorizationEvaluator(ConsumerIDAuthorizationContext authorizationContext) {
        this.authorizationContext = authorizationContext;
    }

    @Override
    public boolean evaluate(final ContainerRequestContext context) {
        if (!authorizationContext.isAuthorizationEnabled()) {
            log.warn("Authorization disabled, bypassing validation");
            return true;
        }

        var consumerId = context.getHeaders().getFirst(CONSUMER_ID_HEADER);
        return authorizationContext.getConsumerIDs().contains(consumerId);
    }
}
