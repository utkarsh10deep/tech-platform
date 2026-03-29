package com.flexiwms.platform.infrastructure.persistence.resources.sql.cdc.data.debezium;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Payload {

    private Source source;
    private JsonNode tableChanges;
    private JsonNode before;
    private JsonNode after;

    @JsonDeserialize(using = OperationTypeDeserializer.class)
    private OperationType op;

    public Source getSource() {
        return source;
    }

    public void setSource(Source source) {
        this.source = source;
    }

    public JsonNode getTableChanges() {
        return tableChanges;
    }

    public void setTableChanges(JsonNode tableChanges) {
        this.tableChanges = tableChanges;
    }

    public JsonNode getBefore() {
        return before;
    }

    public void setBefore(JsonNode before) {
        this.before = before;
    }

    public JsonNode getAfter() {
        return after;
    }

    public void setAfter(JsonNode after) {
        this.after = after;
    }

    public OperationType getOp() {
        return op;
    }

    public void setOp(OperationType op) {
        this.op = op != null ? op : OperationType.fallbackValue();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Payload payload = (Payload) o;
        return Objects.equals(source, payload.source) &&
                Objects.equals(tableChanges, payload.tableChanges) &&
                Objects.equals(before, payload.before) &&
                Objects.equals(after, payload.after) &&
                Objects.equals(op, payload.op);
    }

    @Override
    public int hashCode() {
        return Objects.hash(source, tableChanges, before, after, op);
    }

    @Override
    public String toString() {
        return "Payload{" +
                "source=" + source +
                ", tableChanges=" + tableChanges +
                ", before=" + before +
                ", after=" + after +
                ", op=" + op +
                '}';
    }
}
