package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq;


import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.authentication.BasicAuthentication;
import com.flexiwms.platform.infrastructure.authentication.MutualTlsAuthentication;
import com.flexiwms.platform.infrastructure.authentication.certificate.CertValidator;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.utils.SSLUtil;
import com.ibm.mq.jms.MQConnectionFactory;
import com.ibm.msg.client.jms.JmsConstants;
import com.ibm.msg.client.wmq.common.CommonConstants;

import javax.jms.ConnectionFactory;
import javax.jms.JMSException;

public class IBMMQJMSHelper {

    private static final String KEYSTORE = "keystore";
    private static final String TRUSTSTORE = "truststore";

    private IBMMQJMSHelper() {
    }

    public static ConnectionFactory createConnectionFactory(final JMSDefinition definition) throws JMSException {
        final var mqDefinition = (IBMMQDefinition) definition;
        final var connectionFactory = new MQConnectionFactory();
        connectionFactory.setHostName(mqDefinition.getResolvedHost());
        connectionFactory.setChannel(mqDefinition.getChannel());
        connectionFactory.setPort(mqDefinition.getResolvedPort());
        connectionFactory.setQueueManager(mqDefinition.getQueueManagerName());
        connectionFactory.setTransportType(CommonConstants.WMQ_CM_CLIENT);
        connectionFactory.setClientReconnectOptions(CommonConstants.WMQ_CLIENT_RECONNECT_Q_MGR);
        connectionFactory.setIntProperty(
                CommonConstants.WMQ_CLIENT_RECONNECT_TIMEOUT,
                definition.getRetryTimeoutInSeconds()
        );

        final var authentication = Settings.getInstance().getAuthentication(mqDefinition.getAuthId());
        if (authentication != null) {
            switch (authentication.getType()) {
                case BASIC:
                    final var tlsAuth = (BasicAuthentication) authentication;
                    connectionFactory.setBooleanProperty(JmsConstants.CAPABILITY_USERNAME_PASSWORD, true);
                    connectionFactory.setStringProperty(JmsConstants.USERID, tlsAuth.getUserName());
                    connectionFactory.setStringProperty(JmsConstants.PASSWORD, tlsAuth.getPassword());
                    break;

                case MUTUAL_TLS:
                    final var mutualAuth = (MutualTlsAuthentication) authentication;
                    mutualAuth.getCipherSuite().ifPresent(connectionFactory::setSSLCipherSuite);
                    connectionFactory.setSSLSocketFactory(
                            SSLUtil.setupMTLSSocketFactory(mutualAuth).getSSLSocketFactory()
                    );

                    CertValidator.getInstance().register(
                            definition.getIdentifier() + "_" + KEYSTORE,
                            mutualAuth.getKeyStorePath(),
                            mutualAuth.getKeyStorePassword()
                    );
                    CertValidator.getInstance().register(
                            definition.getIdentifier() + "_" + TRUSTSTORE,
                            mutualAuth.getTrustStorePath(),
                            mutualAuth.getTrustStorePassword()
                    );
                    break;

                default:
                    throw new NonTransientException(
                            "Only basic or mutual tls authentication is supported by IBM MQ"
                    );
            }
        }

        return connectionFactory;
    }
}
