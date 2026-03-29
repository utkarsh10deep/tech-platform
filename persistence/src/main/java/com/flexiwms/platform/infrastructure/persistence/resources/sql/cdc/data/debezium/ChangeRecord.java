package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ChangeRecord {

    private JsonNode schema;
    private Payload payload;

    public JsonNode getSchema() {
        return schema;
    }

    public void setSchema(JsonNode schema) {
        this.schema = schema;
    }

    public Payload getPayload() {
        return payload;
    }

    public void setPayload(Payload payload) {
        this.payload = payload;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ChangeRecord that = (ChangeRecord) o;
        return Objects.equals(schema, that.schema) && Objects.equals(payload, that.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(schema, payload);
    }

    @Override
    public String toString() {
        return "ChangeRecord{" +
                "schema=" + schema +
                ", payload=" + payload +
                '}';
    }
}
