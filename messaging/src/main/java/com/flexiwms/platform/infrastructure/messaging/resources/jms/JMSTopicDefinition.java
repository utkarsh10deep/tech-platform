package com.flexiwms.platform.infrastructure.messaging.resources.jms;

public interface JMSTopicDefinition extends JMSDefinition{
    boolean isShared();
    boolean isDurable();
    String getSubscriberName();
}
