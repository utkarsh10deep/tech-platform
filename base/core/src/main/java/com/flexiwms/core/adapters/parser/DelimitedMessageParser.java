package com.flexiwms.core.adapters.parser;

import com.google.gson.JsonObject;
import com.flexiwms.core.adapters.parser.exception.MessageException;
import com.flexiwms.core.adapters.parser.exception.MessageParserException;
import com.flexiwms.core.adapters.parser.schema.XMLSchema;
import com.flexiwms.platform.infrastructure.data.Message;
import com.flexiwms.platform.infrastructure.operation.OperationContext;

import java.util.Map;

public class DelimitedMessageParser implements MessageParser {

    private Map<String, Object> additionalProperties;
    private JsonObject jsonObject;

    @Override
    public void parseFromText(Message message, XMLSchema schema, OperationContext operationContext) throws MessageException {
        var delimiter = schema.getDelimiterForRegex();
        if (delimiter != null) {
            var data = message.getData();
            var delimited = new String(data).split(delimiter);
            var conversionHelper = new XMLMappingConversionHelper();

            DelimitedJsonMessage delimitedJsonMessage = conversionHelper.parseToJson(delimited, schema, operationContext);
            additionalProperties = delimitedJsonMessage.getAdditionalProperties();
            jsonObject = delimitedJsonMessage.getJsonObject();
        } else {
            throw new MessageParserException("Delimiter is not specified in XML schema");
        }
    }

    public JsonObject getJson() {
        return jsonObject;
    }

    public Map<String, Object> getProperties() {
        return additionalProperties;
    }

    @Override
    public String parseToText(Object object, XMLSchema xmlSchema, OperationContext context) throws MessageParserException {
        var maxSize = xmlSchema.getMaxSize();
        if (maxSize != null) {
            var xmlHelper = new XMLMappingConversionHelper();
            return xmlHelper.parseToDelimited(object, xmlSchema, maxSize, context);
        } else {
            throw new MessageParserException("Attribute max-size is not specified in XML schema");
        }
    }
}
