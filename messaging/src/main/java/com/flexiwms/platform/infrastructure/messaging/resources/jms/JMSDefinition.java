package com.flexiwms.platform.infrastructure.messaging.resources.jms;


import com.flexiwms.platform.infrastructure.resources.ConsumableDefinition;

public interface JMSDefinition extends ConsumableDefinition {

    String getQueueManagerName();

    String getDestinationName();

    String getChannel();

    String getResolvedHost();

    Integer getResolvedPort();

    int getDeliveryDelay();

    int getPollDelay();

    String getAuthId();

    String getClientId();

    boolean useClientId();

    String getMessageType();

    int getRetryTimeoutInSeconds();
}
