package com.flexiwms.core.adapters.parser;

import com.flexiwms.core.adapters.decorator.FieldDecorator;
import com.flexiwms.core.adapters.parser.exception.MessageParserException;
import com.flexiwms.core.adapters.parser.exception.MetadataReaderException;
import com.flexiwms.core.adapters.parser.schema.FieldDescriptor;
import com.flexiwms.core.adapters.parser.schema.XMLSchema;
import com.flexiwms.core.adapters.parser.schema.XMLSchemaPath;
import com.flexiwms.core.adapters.parser.schema.XMLValidator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_ADDITIONAL;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_DEFAULT;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_DELIMITER;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_FIELD_DECORATOR;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_FIELD_NAME;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_IGNORE;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_INCOMING_FORMAT;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_MAX_SIZE;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_OUTGOING_FORMAT;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_ATTR_POS_INDEX;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_ARRAY;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_FIELD;
import static com.flexiwms.core.adapters.parser.XMLMappingConstants.XML_NODE_MAPPING_OBJECT;

public class XMLMetaDataReader {

    private static final Logger log = LogManager.getLogger(XMLMetaDataReader.class);

    private XMLMetaDataReader() {
    }

    public static XMLSchema loadXMLSchema(XMLSchemaPath path) {
        try {
            var resourcePath = path.getXmlPath();
            XMLValidator.validateXMLSchema(path.getXsdPath(), resourcePath);

            final var factory = DocumentBuilderFactory.newInstance();

            /*
             * Short description: XML parsers should not be vulnerable to XXE attacks
             * Category: Vulnerability | Blocker | java:S2755
             * Summary: Modify this if XML ever need to include doc type
             */
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            final var dBuilder = factory.newDocumentBuilder();
            final var document = dBuilder.parse(XMLMetaDataReader.class.getClassLoader().getResourceAsStream(resourcePath));
            Element rootNode = document.getDocumentElement();
            var childNodes = rootNode.getChildNodes();
            List<FieldDescriptor> mappings = new ArrayList<>();
            mappings = getChildNodes(childNodes, mappings, null);

            String delimiter = getNodeValue(rootNode, XML_ATTR_DELIMITER);
            String maxSize = getNodeValue(rootNode, XML_ATTR_MAX_SIZE);
            String outgoingFormat = getNodeValue(rootNode, XML_ATTR_OUTGOING_FORMAT);
            String incomingFormat = getNodeValue(rootNode, XML_ATTR_INCOMING_FORMAT);
            return new XMLSchema(mappings, delimiter, maxSize, outgoingFormat, incomingFormat);
        } catch (ParserConfigurationException | IOException | SAXException ex) {
            throw new MessageParserException("Error from " + path.getXmlPath(), ex);
        }
    }

    private static String getNodeValue(Element element, String attribute) {
        return Optional.ofNullable(element.getAttributes().getNamedItem(attribute))
                .map(Node::getNodeValue)
                .orElse(null);
    }

    private static List<FieldDescriptor> getChildNodes(NodeList childNodes, List<FieldDescriptor> list, FieldDescriptor parent) {
        if (childNodes == null) {
            return list;
        }

        var childSize = childNodes.getLength();
        for (int i = 0; i < childSize; i++) {
            int position = i;
            var childNode = childNodes.item(i);
            if (childNode.getNodeType() == Node.ELEMENT_NODE) {
                var childNodeName = childNode.getNodeName();
                switch (childNodeName) {
                    case XML_NODE_MAPPING_FIELD:
                        Optional.of(childNode.getAttributes())
                                .ifPresentOrElse(value -> getChildNodesFromField(value, list, parent, childNodeName),
                                        () -> logMissingAttribute(XML_NODE_MAPPING_FIELD, position));
                        break;
                    case XML_NODE_MAPPING_ARRAY, XML_NODE_MAPPING_OBJECT:
                        populateChildNodeAttributes(childNode, list, parent, position);
                        break;
                    default:
                        log.debug("Unknown switch case: " + childNodeName);
                }
            }
        }

        return list;
    }

    private static void getChildNodesFromField(NamedNodeMap value, List<FieldDescriptor> list,
                                               FieldDescriptor parent, String childNodeName) {

        var xmlMapping = createXMLMapping(value, childNodeName);

        if (parent != null) {
            parent.getChildNodes().add(xmlMapping);
        } else {
            list.add(xmlMapping);
        }
    }

    private static void populateChildNodeAttributes(Node childNode, List<FieldDescriptor> list,
                                                    FieldDescriptor parent, int position) {

        Optional.of(childNode.getAttributes())
                .ifPresentOrElse(value -> {
                            var xmlMapping = createXMLMapping(value, childNode.getNodeName());

                            if (parent != null) {
                                parent.getChildNodes().add(xmlMapping);
                            } else {
                                list.add(xmlMapping);
                            }

                            var children = childNode.getChildNodes();
                            getChildNodes(children, list, xmlMapping);
                        },
                        () -> logMissingAttribute(childNode.getNodeName(), position));
    }

    private static FieldDescriptor createXMLMapping(NamedNodeMap value, String childNodeName) {
        var xmlMapping = new FieldDescriptor();
        xmlMapping.setNodeName(childNodeName);

        Optional.ofNullable(value.getNamedItem(XML_ATTR_FIELD_NAME)).map(Node::getNodeValue)
                .ifPresent(xmlMapping::setFieldName);
        Optional.ofNullable(value.getNamedItem(XML_ATTR_DEFAULT)).map(Node::getNodeValue)
                .ifPresent(xmlMapping::setDefaultValue);
        Optional.ofNullable(value.getNamedItem(XML_ATTR_POS_INDEX)).map(Node::getNodeValue)
                .map(Integer::valueOf)
                .ifPresent(xmlMapping::setPositionIndex);
        Optional.ofNullable(value.getNamedItem(XML_ATTR_IGNORE)).map(Node::getNodeValue)
                .map(Boolean::parseBoolean)
                .ifPresent(xmlMapping::setIgnore);
        Optional.ofNullable(value.getNamedItem(XML_ATTR_ADDITIONAL)).map(Node::getNodeValue)
                .map(Boolean::parseBoolean)
                .ifPresent(xmlMapping::setAdditional);
        Optional.ofNullable(value.getNamedItem(XML_ATTR_FIELD_DECORATOR))
                .map(Node::getNodeValue)
                .map(XMLMetaDataReader::getFieldDecorator)
                .ifPresent(xmlMapping::setDecorator);

        return xmlMapping;
    }

    private static FieldDecorator getFieldDecorator(String nodeValue) { // TODO : Provide parameterized for this generic - JIRA
        try {
            var decoratorObj = Class.forName(nodeValue)
                    .getDeclaredConstructor()
                    .newInstance();
            if (decoratorObj instanceof FieldDecorator) {
                return (FieldDecorator) decoratorObj;
            } else {
                throw new MetadataReaderException("Decorator class must be a subtype of " + FieldDecorator.class);
            }
        } catch (ClassNotFoundException | InvocationTargetException |
                 InstantiationException | IllegalAccessException |
                 NoSuchMethodException ex) {
            throw new MetadataReaderException(ex);
        }
    }

    private static void logMissingAttribute(String nodeName, int position) {
        log.debug("Attribute missing from {} at element node index {}", nodeName, position);
    }
}
