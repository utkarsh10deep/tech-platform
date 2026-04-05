package com.flexiwms.core.adapters.parser.schema;

public class XMLSchemaPath {
    private final String xsdPath;
    private final String xmlPath;

    public XMLSchemaPath(String xsdPath, String xmlPath) {
        this.xsdPath = xsdPath;
        this.xmlPath = xmlPath;
    }
    public String getXsdPath() {
        return xsdPath;
    }
    public String getXmlPath() {
        return xmlPath;
    }
}
