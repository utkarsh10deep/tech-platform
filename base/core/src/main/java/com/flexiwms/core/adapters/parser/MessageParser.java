package com.flexiwms.core.adapters.parser;

import com.flexiwms.core.adapters.parser.exception.MessageParserException;
import com.flexiwms.core.adapters.parser.schema.XMLSchema;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

public interface MessageParser {
    void parseFromText(Message message, XMLSchema xmlSchema, OperationContext context) throws MessageParserException;
    String parseToText(Object object, XMLSchema xmlSchema, OperationContext context) throws MessageParserException;
}
