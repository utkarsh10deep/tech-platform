package com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.pubsub;

import com.flexiwms.platform.infrastructure.data.ResourceProperties;
import com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.IBMMQJMSHelper;
import com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.IBMMQProperties;
import com.flexiwms.platform.infrastructure.messaging.resources.ibmmq.IBMMQWriteResult;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSDefinition;
import com.flexiwms.platform.infrastructure.messaging.resources.jms.JMSTopicOperations;
import com.flexiwms.platform.infrastructure.operation.write.WriteResult;

import javax.jms.ConnectionFactory;
import javax.jms.JMSException;

public class IBMMQPubSubOperations extends JMSTopicOperations {

    @Override
    protected ConnectionFactory createConnectionFactory(final JMSDefinition definition) throws JMSException {
        return IBMMQJMSHelper.createConnectionFactory(definition);
    }

    @Override
    protected WriteResult createWriteResult(final byte[] data) {
        return new IBMMQWriteResult(data);
    }

    @Override
    protected ResourceProperties createResourceProperties() {
        return new IBMMQProperties();
    }
}
