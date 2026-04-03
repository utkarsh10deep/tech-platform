package com.flexiWMS.common.auth.filter.consumer;

import com.flexiwms.platform.api.config.AuthorizationContext;

import java.util.List;

public class ConsumerIDAuthorizationContext implements AuthorizationContext {

    private final List<String> consumerIDs;

    private final boolean isEnabled;

    public ConsumerIDAuthorizationContext(List<String> consumerIDs) {
        this(consumerIDs, true);
    }

    public ConsumerIDAuthorizationContext(List<String> consumerIDs, boolean isEnabled) {
        this.consumerIDs = consumerIDs;
        this.isEnabled = isEnabled;
    }

    public List<String> getConsumerIDs() {
        return consumerIDs;
    }

    @Override
    public boolean isAuthorizationEnabled() {
        return isEnabled;
    }
}
