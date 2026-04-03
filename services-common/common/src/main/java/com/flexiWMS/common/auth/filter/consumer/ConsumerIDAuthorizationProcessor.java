package com.flexiWMS.common.auth.filter.consumer;


import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.api.config.PlatformAPISettings;
import com.flexiwms.platform.api.filters.authorization.AuthorizationEvaluator;
import com.flexiwms.platform.api.filters.authorization.AuthorizationProcessor;
import com.flexiwms.platform.api.filters.authorization.AuthorizationValidator;

public class ConsumerIDAuthorizationProcessor extends AuthorizationProcessor {

    private static final ConsumerIDAuthorizationProcessor instance = new ConsumerIDAuthorizationProcessor();

    private final ConsumerIDAuthorizationValidator validator;
    private final ConsumerIDAuthorizationEvaluator evaluator;

    public ConsumerIDAuthorizationProcessor() {
        ConsumerIDAuthorizationContext authorizationContext =
                (ConsumerIDAuthorizationContext) PlatformAPISettings.getInstance().getAuthorizationContext();

        if (authorizationContext == null) {
            throw new NonTransientException("ConsumerIDAuthorizationContext is not instantiated correctly");
        }

        this.validator = new ConsumerIDAuthorizationValidator(authorizationContext);
        this.evaluator = new ConsumerIDAuthorizationEvaluator(authorizationContext);
    }

    @Override
    public AuthorizationValidator getValidator() {
        return validator;
    }

    @Override
    public AuthorizationEvaluator getEvaluator() {
        return evaluator;
    }

    public static ConsumerIDAuthorizationProcessor getInstance() {
        return instance;
    }
}
