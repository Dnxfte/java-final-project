package ua.converter.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;
import ua.converter.utils.XmlNames;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;

public final class XmlParser implements FileParser {
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    @Override
    public JsonNode parse(Reader input) throws IOException {
        try {
            var factory = DocumentBuilderFactory.newDefaultNSInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setAttribute("jdk.xml.maxElementDepth", "256");
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            Element root = builder.parse(source(input)).getDocumentElement();
            JsonNode data = readElement(root);
            if ("rows".equals(root.getTagName())) {
                if (data.isTextual() && data.textValue().isBlank()) {
                    return JSON.arrayNode();
                }
                if (data.size() == 1 && data.has("row")) {
                    JsonNode row = data.get("row");
                    return row.isArray() ? row : JSON.arrayNode().add(row);
                }
            }
            return data;
        } catch (SAXParseException e) {
            throw new IOException("Некоректний XML, рядок " + e.getLineNumber() + ", стовпець "
                    + e.getColumnNumber() + ". Перевірте синтаксис і приберіть DOCTYPE.", e);
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Не вдалося прочитати XML.", e);
        }
    }

    private InputSource source(Reader input) throws IOException {
        var reader = new PushbackReader(input) {
            @Override
            public void close() {
                // The caller owns the reader.
            }
        };
        int first = reader.read();
        if (first != -1 && first != '\uFEFF') {
            reader.unread(first);
        }
        return new InputSource(reader);
    }

    private JsonNode readElement(Element element) throws IOException {
        ObjectNode fields = JSON.objectNode();
        var attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attr = attributes.item(i);
            fields.put("@" + XmlNames.decode(attr), attr.getNodeValue());
        }

        StringBuilder text = new StringBuilder();
        boolean hasElements = false;
        for (Node node = element.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element child) {
                hasElements = true;
                append(fields, XmlNames.decode(child), readElement(child));
            } else if (node.getNodeType() == Node.TEXT_NODE || node.getNodeType() == Node.CDATA_SECTION_NODE) {
                text.append(node.getNodeValue());
            }
        }

        if (fields.isEmpty()) {
            return JSON.textNode(text.toString());
        }
        if (hasElements && !text.toString().isBlank()) {
            throw new IOException("Конвертер не підтримує поєднання тексту й дочірніх тегів у <"
                    + element.getTagName() + ">.");
        }
        if (!hasElements && !text.isEmpty()) {
            fields.put("#text", text.toString());
        }
        return fields;
    }

    private void append(ObjectNode fields, String name, JsonNode value) {
        JsonNode previous = fields.get(name);
        if (previous == null) {
            fields.set(name, value);
        } else if (previous instanceof ArrayNode array) {
            array.add(value);
        } else {
            fields.putArray(name).add(previous).add(value);
        }
    }
}
