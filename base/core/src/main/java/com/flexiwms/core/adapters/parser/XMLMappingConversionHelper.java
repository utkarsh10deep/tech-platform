package com.flexiwms.core.adapters.parser;

import com.google.common.base.Preconditions;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.flexiwms.core.adapters.parser.exception.MessageProcessorException;
import com.flexiwms.core.adapters.parser.schema.FieldDescriptor;
import com.flexiwms.core.adapters.parser.schema.FormatType;
import com.flexiwms.core.adapters.parser.schema.XMLSchema;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.infrastructure.tracing.headers.PlatformTraceHeaders;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_DELIMITER_DEFAULT;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_ARRAY;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_FIELD;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_OBJECT;

public class XMLMappingConversionHelper {

    private static final String DELIMITED_OPENING_BRACKET = "[";
    private static final String DELIMITED_CLOSING_BRACKET = "]";
    private static final String COMMA_DELIMITER = ",";

    public DelimitedJsonMessage parseToJson(String[] delimited, XMLSchema schema, OperationContext operationContext) {

        if (schema.getOutgoingFormat().equals(FormatType.JSON)) {
            Map<String, Object> additionalProperties = new HashMap<>();
            final JsonObject convertedJsonObject = new JsonObject();

            schema.getMappings().forEach(value -> {
                if (!value.hasIgnore() && !value.getAdditional()) {
                    extractValue(delimited, value, convertedJsonObject, operationContext);
                } else if (value.getAdditional()) {
                    var positionArrayIndex = value.getPositionIndex() - 1;
                    additionalProperties.put(value.getFieldName(), delimited[positionArrayIndex]);
                }
            });

            return new DelimitedJsonMessage(convertedJsonObject, additionalProperties);
        }
        return null;
    }

    private void extractValue(String[] delimited, FieldDescriptor value, JsonObject json, OperationContext operationContext) {
        switch (value.getNodeName()) {
            case XML_NODE_MAPPING_FIELD:
                addJsonProperty(delimited, value, json, operationContext);
                break;
            case XML_NODE_MAPPING_ARRAY:
                if (canCreateChildProperty(delimited, value, operationContext)) {
                    var childJsonObject = new JsonObject();
                    value.getChildNodes().forEach(childNode ->
                            extractValue(delimited, childNode, childJsonObject, operationContext));

                    var jsonArray = new JsonArray();
                    jsonArray.add(childJsonObject);
                    json.add(value.getFieldName(), jsonArray);
                }
                break;
            case XML_NODE_MAPPING_OBJECT:
                if (canCreateChildProperty(delimited, value, operationContext)) {
                    var jsonObject = new JsonObject();
                    value.getChildNodes().forEach(childNode ->
                            extractValue(delimited, childNode, jsonObject, operationContext));
                    json.add(value.getFieldName(), jsonObject);
                }
                break;
            default:
                // do nothing
        }
    }

    private boolean canCreateChildProperty(String[] delimited, FieldDescriptor value, OperationContext operationContext) {
        var pos = value.getPositionIndex();
        if (pos != null) {
            var decorator = value.getDecorator();
            if (decorator != null) {
                var delimitedValue = getDelimitedValue(delimited, pos - 1);
                var decoratedValue = decorator.fromString(delimitedValue, operationContext);
                return decoratedValue != null;
            }
        }
        return true;
    }

    private void addJsonProperty(String[] delimited, FieldDescriptor value, JsonObject json, OperationContext operationContext) {
        var pos = value.getPositionIndex() - 1;
        var decorator = value.getDecorator();

        if (decorator == null) {
            addJsonPropertyWithoutDecorator(delimited, value, json, pos);
        } else {
            addJsonPropertyWithDecorator(delimited, value, json, pos, operationContext);
        }
    }

    private void addJsonPropertyWithoutDecorator(String[] delimited, FieldDescriptor value, JsonObject json, int position) {
        if (position < 0) {
            json.addProperty(value.getFieldName(), value.getDefaultValue());
        } else {
            json.addProperty(value.getFieldName(), getDelimitedValue(delimited, position));
        }
    }

    private void addJsonPropertyWithDecorator(String[] delimited, FieldDescriptor value, JsonObject json,
                                              int position, OperationContext operationContext) {

        Object decoratedValue;
        if (position < 0) {
            decoratedValue = value.getDecorator().fromString(value.getDefaultValue(), operationContext);
        } else {
            decoratedValue = value.getDecorator().fromString(getDelimitedValue(delimited, position), operationContext);
        }

        if (decoratedValue != null) {
            if (decoratedValue instanceof Number) {
                json.addProperty(value.getFieldName(), (Number) decoratedValue);
            } else if (decoratedValue instanceof Boolean) {
                json.addProperty(value.getFieldName(), (Boolean) decoratedValue);
            } else if (decoratedValue instanceof Character) {
                json.addProperty(value.getFieldName(), (Character) decoratedValue);
            } else if (decoratedValue instanceof String) {
                json.addProperty(value.getFieldName(), (String) decoratedValue);
            } else {
                throw new MessageProcessorException("Json object does not support given class type. " + decoratedValue.getClass());
            }
        }
    }

    private String getDelimitedValue(String[] delimited, int position) {
        try {
            return delimited[position];
        } catch (ArrayIndexOutOfBoundsException ex) {
            throw new MessageProcessorException(ex);
        }
    }

    public String parseToDelimited(Object object, XMLSchema xmlSchema, String maxSize, OperationContext context) {

        Preconditions.checkNotNull(maxSize);

        var strings = new String[Integer.parseInt(maxSize)];

        xmlSchema.getMappings().forEach(xmlMappingElement -> {
            if (xmlMappingElement.getAdditional()) {
                if (xmlSchema.getIncomingFormat().equals(FormatType.JSON)) {
                    storeValue(strings, xmlMappingElement, new JSONObject(object), context);
                } else {
                    var additionalName = xmlMappingElement.getFieldName();
                    if (Objects.nonNull(additionalName)) {
                        var positionIndex = xmlMappingElement.getPositionIndex() - 1;
                        Optional.ofNullable(getOperationContextProperties(context).get(additionalName))
                                .ifPresentOrElse(value -> strings[positionIndex] = value.toString(),
                                        () -> strings[positionIndex] = "");
                    }
                }
            }
        });

        var delimiter = Optional.ofNullable(xmlSchema.getDelimiter()).orElse(XML_DELIMITER_DEFAULT);
        return String.join(delimiter, Arrays.asList(strings));
    }

    private Map<String, Object> getOperationContextProperties(OperationContext operationContext) {
        var properties = new HashMap<String, Object>();
        properties.putAll(operationContext.getAdditionalTrace());
        properties.putAll(operationContext.getProperties());
        properties.putAll(operationContext.getPropagatedProperties());
        properties.put(PlatformTraceHeaders.getInstance().getTraceIdKey(),
                operationContext.getTraceInfo().getTraceId());
        return properties;
    }

    private void storeValue(String[] strings, FieldDescriptor value, Object json, OperationContext context) {
        switch (value.getNodeName()) {
            case XML_NODE_MAPPING_FIELD:
                storeValueForField(strings, value, json, context);
                break;
            case XML_NODE_MAPPING_ARRAY:
                storeValueForArray(strings, value, json, context);
                break;
            case XML_NODE_MAPPING_OBJECT:
                storeValueForObject(strings, value, json, context);
                break;
            default:
                // do nothing
        }
    }

    private void storeValueForField(String[] strings, FieldDescriptor value, Object json, OperationContext context) {
        var positionIndex = value.getPositionIndex() - 1;
        if (positionIndex < 0) {
            throw new MessageProcessorException("Mapping element contains negative position-index for delimited message");
        }

        String finalValue = getValueFromJson(value, json, context);
        var decorator = value.getDecorator();

        if (decorator == null) {
            storeMultipleValueForField(strings, positionIndex, finalValue);
        } else {
            if (finalValue != null && finalValue.startsWith(DELIMITED_OPENING_BRACKET)
                    && finalValue.endsWith(DELIMITED_CLOSING_BRACKET)) {
                strings[positionIndex] = finalValue;
            } else {
                storeMultipleValueForField(strings, positionIndex,
                        decorator.fromString(finalValue, context).toString());
            }
        }
    }

    private void storeMultipleValueForField(String[] strings, int positionIndex, String valueToBeAdded) {
        var stringAtIndex = strings[positionIndex];
        if (stringAtIndex == null) {
            strings[positionIndex] = valueToBeAdded == null ? "" : valueToBeAdded;
        } else {
            if (stringAtIndex.equals(DELIMITED_OPENING_BRACKET + DELIMITED_CLOSING_BRACKET)) {
                strings[positionIndex] = stringAtIndex.substring(0,
                        stringAtIndex.lastIndexOf(DELIMITED_CLOSING_BRACKET))
                        + (valueToBeAdded == null ? "" : valueToBeAdded)
                        + DELIMITED_CLOSING_BRACKET;
            } else if (stringAtIndex.startsWith(DELIMITED_OPENING_BRACKET)
                    && stringAtIndex.endsWith(DELIMITED_CLOSING_BRACKET)) {
                strings[positionIndex] = stringAtIndex.substring(0,
                        stringAtIndex.lastIndexOf(DELIMITED_CLOSING_BRACKET))
                        + COMMA_DELIMITER
                        + (valueToBeAdded == null ? "" : valueToBeAdded)
                        + DELIMITED_CLOSING_BRACKET;
            } else {
                strings[positionIndex] = DELIMITED_OPENING_BRACKET
                        + stringAtIndex
                        + COMMA_DELIMITER
                        + valueToBeAdded
                        + DELIMITED_CLOSING_BRACKET;
            }
        }
    }

    private void storeValueForArray(String[] strings, FieldDescriptor value, Object json, OperationContext context) {
        var fieldName = value.getFieldName();
        if (fieldName != null) {
            var positionIndex = value.getPositionIndex();
            var decorator = value.getDecorator();

            if (positionIndex != null && decorator != null) {
                var jsonValue = getFieldValueFromJsonObject((JSONObject) json, fieldName);
                var decorated = decorator.toString(jsonValue, context);
                storeMultipleValueForField(strings, positionIndex - 1, decorated != null ? decorated : "");
            } else {
                value.getChildNodes().forEach(childNode ->
                        storeFieldValues(fieldName, strings, context, json, childNode));
            }
        } else {
            throw new MessageProcessorException("mapping-array doesn't have expected field name");
        }
    }

    private void storeFieldValues(String fieldName, String[] strings, OperationContext context,
                                  Object json, FieldDescriptor childNode) {

        if (json instanceof JSONObject jsonObject) {
            var jsonValue = getFieldValueFromJsonObject(jsonObject, fieldName);

            if (jsonValue == null) {
                storeMultipleValueForField(strings, childNode.getPositionIndex() - 1, "");
                return;
            }

            if (jsonValue instanceof JSONObject) {
                storeValue(strings, childNode, jsonValue, context);
            } else if (jsonValue instanceof JSONArray) {
                storeValueForArrayElements(strings, childNode, jsonValue, context);
            }
        } else if (json instanceof JSONArray) {
            storeValueForArrayElements(strings, childNode, json, context);
        }
    }

    private void storeValueForArrayElements(String[] strings, FieldDescriptor childNode,
                                            Object json, OperationContext context) {

        var positionIndex = childNode.getPositionIndex();
        if (positionIndex != null) {
            var stringIndex = positionIndex - 1;
            var stringAtIndex = strings[stringIndex];
            if (stringAtIndex == null) {
                strings[stringIndex] = DELIMITED_OPENING_BRACKET + DELIMITED_CLOSING_BRACKET;
            }
        }

        for (int i = 0; i < ((JSONArray) json).length(); i++) {
            storeValue(strings, childNode, ((JSONArray) json).get(i), context);
        }
    }

    private void storeValueForObject(String[] strings, FieldDescriptor value,
                                     Object json, OperationContext context) {

        var fieldName = value.getFieldName();
        if (fieldName != null) {
            value.getChildNodes().forEach(childNode ->
                    storeValue(strings, childNode,
                            ((JSONObject) json).get(fieldName), context));
        } else {
            throw new MessageProcessorException("mapping-object doesn't have expected field name");
        }
    }

    private String getValueFromJson(FieldDescriptor value, Object json, OperationContext context) {
        if (value.hasIgnore()) {
            return null;
        }

        if (json == null) {
            return value.getDefaultValue();
        }

        if (json instanceof JSONObject) {
            return getValueFromJsonObject(value, json);
        } else if (json instanceof JSONArray) {
            return getValueFromJSONArray(value, json, context);
        }

        return null;
    }

    private String getValueFromJsonObject(FieldDescriptor value, Object json) {
        if (value.getFieldName() != null) {
            var jsonValue = getFieldValueFromJsonObject((JSONObject) json, value.getFieldName());
            if (Objects.isNull(jsonValue)) {
                return value.getDefaultValue();
            } else {
                return jsonValue.toString();
            }
        } else if (value.getDefaultValue() != null) {
            return value.getDefaultValue();
        }

        return null;
    }

    private String getValueFromJSONArray(FieldDescriptor value, Object json, OperationContext context) {
        var decorator = value.getDecorator();
        var builder = new StringBuilder();
        builder.append(DELIMITED_OPENING_BRACKET);

        for (int i = 0; i < ((JSONArray) json).length(); i++) {
            var theValue = getValueFromJson(value, ((JSONArray) json).get(i), context);

            if (decorator == null) {
                builder.append(theValue);
                builder.append(COMMA_DELIMITER);
            } else {
                builder.append(decorator.fromString(theValue, context).toString());
                builder.append(COMMA_DELIMITER);
            }
        }

        builder.deleteCharAt(builder.lastIndexOf(COMMA_DELIMITER));
        builder.append(DELIMITED_CLOSING_BRACKET);
        return builder.toString();
    }

    private Object getFieldValueFromJsonObject(JSONObject jsonObject, String fieldName) {
        var hasFieldName = jsonObject.has(fieldName);
        return hasFieldName ? jsonObject.get(fieldName) : null;
    }
}
