package com.flexiwms.common.auth.filter.consumer;

import com.google.common.base.Strings;
import com.flexiwms.platform.api.config.AuthorizationContext;
import com.flexiwms.platform.api.filters.authorization.AuthorizationValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.container.ContainerRequestContext;
import java.util.Map;
import java.util.stream.Collectors;

import static com.flexiwms.common.auth.filter.consumer.ConsumerIDAuthorizationFilter.CONSUMER_ID_HEADER;

public class ConsumerIDAuthorizationValidator implements AuthorizationValidator {

    private static final Logger log = LogManager.getLogger(ConsumerIDAuthorizationValidator.class);

    private final AuthorizationContext authorizationContext;

    public ConsumerIDAuthorizationValidator(AuthorizationContext authorizationContext) {
        this.authorizationContext = authorizationContext;
    }

    @Override
    public boolean validate(final ContainerRequestContext context) {
        if (!authorizationContext.isAuthorizationEnabled()) {
            log.warn("Authorization disabled, bypassing validation");
            return true;
        }

        Map<String, String> headers = context.getHeaders().entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> entry.getKey().toUpperCase(),
                        entry -> entry.getValue().stream().findFirst().orElse(null)
                ));

        boolean authorize = !Strings.isNullOrEmpty(headers.get(CONSUMER_ID_HEADER));

        if (!authorize) {
            log.warn("Failed to authorize request. Headers in request must include the following to be authorized: {}", CONSUMER_ID_HEADER);
        }

        return authorize;
    }
}
