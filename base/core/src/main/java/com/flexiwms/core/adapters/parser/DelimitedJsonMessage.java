package com.flexiwms.core.adapters.parser;

import com.google.gson.JsonObject;

import java.util.Map;

public class DelimitedJsonMessage {

    private Map<String, Object> additionalProperties;
    private JsonObject jsonObject;

    public DelimitedJsonMessage(JsonObject jsonObject, Map<String, Object> properties) {
        this.jsonObject = jsonObject;
        this.additionalProperties = properties;
    }

    public Map<String, Object> getAdditionalProperties() {
        return additionalProperties;
    }

    public JsonObject getJsonObject() {
        return jsonObject;
    }
}
