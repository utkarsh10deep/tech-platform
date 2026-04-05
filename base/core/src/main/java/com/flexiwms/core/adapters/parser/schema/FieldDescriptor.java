package com.flexiwms.core.adapters.parser.schema;

import com.flexiwms.core.adapters.decorator.FieldDecorator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FieldDescriptor {
    private boolean ignore;
    private String nodeName;
    private String fieldName;
    private boolean additional;
    private Integer positionIndex;
    private String defaultValue;
    private List<FieldDescriptor> childNodes = new ArrayList<>();
    private FieldDecorator<Object> decorator;

    public FieldDecorator<Object> getDecorator() {
        return decorator;
    }

    public void setDecorator(FieldDecorator<Object> decorator) {
        this.decorator = decorator;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public Integer getPositionIndex() {
        return positionIndex;
    }

    public void setPositionIndex(Integer positionIndex) {
        this.positionIndex = positionIndex;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
    }

    public boolean getAdditional() {
        return additional;
    }

    public void setAdditional(boolean additional) {
        this.additional = additional;
    }

    public List<FieldDescriptor> getChildNodes() {
        return childNodes;
    }

    public void setChildNodes(List<FieldDescriptor> childNodes) {
        this.childNodes = childNodes;
    }

    public boolean hasIgnore() {
        return ignore;
    }

    public void setIgnore(boolean ignore) {
        this.ignore = ignore;
    }

    @Override
    public String toString() {
        return "XMLMapping{" +
                "ignore=" + ignore +
                ", nodeName='" + nodeName + '\'' +
                ", fieldName='" + fieldName + '\'' +
                ", additional=" + additional +
                ", positionIndex=" + positionIndex +
                ", defaultValue='" + defaultValue + '\'' +
                ", childNodes=" + childNodes +
                ", decorator=" + Optional.ofNullable(decorator).map(value -> value.getClass().getName()).orElse(null) +
                '}';
    }
}
