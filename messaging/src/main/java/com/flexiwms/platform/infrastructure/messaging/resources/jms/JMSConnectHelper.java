package com.flexiwms.platform.infrastructure.messaging.resources.jms;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.AuthenticationType;
import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.messaging.resources.amq.AMQDefinition;
import com.ibm.mq.jms.MQConnectionFactory;
import com.ibm.msg.client.jms.JmsConstants;
import com.ibm.msg.client.wmq.common.CommonConstants;
import org.apache.activemq.ActiveMQConnectionFactory;

import javax.jms.ConnectionFactory;
import javax.jms.JMSException;

import static com.flexiwms.platform.infrastructure.messaging.resources.amq.p2p.AMQP2PResource.AMQ_P2P_SCHEME;
import static com.flexiwms.platform.infrastructure.messaging.resources.amq.pubsub.AMQPubSubResource.AMQ_PUB_SUB_SCHEME;
import static com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.p2p.IBMMQP2PResource.IBMMQ_P2P_SCHEME;
import static com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub.IBMMQPubSubResource.IBMMQ_PUB_SUB_SCHEME;

public class JMSConnectHelper {

    private JMSConnectHelper() {
    }

    public static ConnectionFactory createConnectionFactory(final JMSDefinition definition) throws JMSException {

        final var authentication = Settings.getInstance().getAuthentication(definition.getAuthId());
        BasicAuthentication auth = null;

        if (authentication != null) {
            if (authentication.getType() != AuthenticationType.BASIC) {
                throw new NonTransientException("Only basic authentication is supported by MQ");
            }
            auth = (BasicAuthentication) authentication;
        }

        switch (definition.getScheme()) {

            case IBMMQ_PUB_SUB_SCHEME, IBMMQ_P2P_SCHEME:
                final var connectionFactory = new MQConnectionFactory();
                connectionFactory.setHostName(definition.getResolvedHost());
                connectionFactory.setChannel(definition.getChannel());
                connectionFactory.setPort(definition.getResolvedPort());
                connectionFactory.setQueueManager(definition.getQueueManagerName());
                connectionFactory.setTransportType(CommonConstants.WMQ_CM_CLIENT);
                connectionFactory.setClientReconnectOptions(CommonConstants.WMQ_CLIENT_RECONNECT_Q_MGR);
                connectionFactory.setIntProperty(
                        CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT,
                        definition.getRetryTimeoutInSeconds()
                );

                if (auth != null) {
                    connectionFactory.setBooleanProperty(JmsConstants.CAPABILITY_USERNAME_PASSWORD, true);
                    connectionFactory.setStringProperty(JmsConstants.USERID, auth.getUserName());
                    connectionFactory.setStringProperty(JmsConstants.PASSWORD, auth.getPassword());
                }

                return connectionFactory;

            case AMQ_PUB_SUB_SCHEME, AMQ_P2P_SCHEME:
                final var amqDefinition = (AMQDefinition) definition;
                final var amqConnectionFactory = new ActiveMQConnectionFactory();

                if (auth != null) {
                    amqConnectionFactory.setUserName(auth.getUserName());
                    amqConnectionFactory.setPassword(auth.getPassword());
                }

                amqConnectionFactory.setBrokerURL(amqDefinition.getResolvedUri());
                return amqConnectionFactory;

            default:
                throw new NonTransientException("cannot determine MQ definition type");
        }
    }
}
