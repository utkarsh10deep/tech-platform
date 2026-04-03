package com.flexiwms.core.adapters.parser.schema;

import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

public class XMLValidator {

    private XMLValidator() {
    }

    public static void validateXMLSchema(String xsdPath, String xmlPath)
            throws ParserConfigurationException, SAXException, IOException {
        validateXMLSchema(xsdPath,
                XMLValidator.class.getClassLoader().getResourceAsStream(xmlPath));
    }

    public static void validateXMLSchema(String xsdPath, InputStream xml)
            throws ParserConfigurationException, SAXException, IOException {

        var xsd = XMLValidator.class.getClassLoader().getResource(xsdPath);
        if (Objects.isNull(xsd)) {
            throw new IOException(xsdPath + " is incorrect or missing");
        }

        DocumentBuilderFactory builderFactory = DocumentBuilderFactory.newInstance();
        builderFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        builderFactory.setNamespaceAware(true);

        DocumentBuilder parser = builderFactory.newDocumentBuilder();
        var document = parser.parse(xml);

        var factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

        Schema schema = factory.newSchema(xsd);
        Validator validator = schema.newValidator();
        validator.validate(new DOMSource(document));
    }
}
