package ua.converter.generator;

import com.fasterxml.jackson.databind.JsonNode;
import org.w3c.dom.DOMException;
import org.w3c.dom.Element;
import ua.converter.utils.XmlNames;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.Writer;
import java.util.regex.Pattern;

public final class XmlGenerator implements FileGenerator {
    private static final Pattern INVALID_CHAR = Pattern.compile(
            "[^\\x09\\x0A\\x0D\\x20-\\x{D7FF}\\x{E000}-\\x{FFFD}\\x{10000}-\\x{10FFFF}]");

    @Override
    public void generate(JsonNode data, Writer output) throws IOException {
        try {
            var document = DocumentBuilderFactory.newDefaultInstance().newDocumentBuilder().newDocument();
            Element root = document.createElement(data.isArray() ? "rows" : "root");
            document.appendChild(root);
            writeElement(root, data, 1);

            var transformer = TransformerFactory.newDefaultInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(document), new StreamResult(output));
        } catch (ParserConfigurationException | TransformerException | DOMException e) {
            throw new IOException("Не вдалося створити XML.", e);
        }
    }

    private void writeElement(Element element, JsonNode data, int depth) throws IOException {
        if (depth > 256) {
            throw new IOException("Вкладеність XML перевищує 256 рівнів.");
        }
        if (data.isArray()) {
            for (JsonNode item : data) {
                append(element, depth == 1 ? "row" : "item", item, depth);
            }
        } else if (data.isObject()) {
            for (var entry : data.properties()) {
                String key = entry.getKey();
                JsonNode value = entry.getValue();
                if (key.startsWith("@")) {
                    element.setAttribute(XmlNames.encode(element.getOwnerDocument(), key.substring(1)), text(value));
                } else if ("#text".equals(key)) {
                    element.setTextContent(text(value));
                } else if (data.has("#text")) {
                    throw new IOException("Поле #text можна поєднувати лише з атрибутами XML.");
                } else if (value.isArray() && !value.isEmpty()) {
                    for (JsonNode item : value) {
                        append(element, key, item, depth);
                    }
                } else {
                    append(element, key, value, depth);
                }
            }
        } else {
            element.setTextContent(text(data));
        }
    }

    private void append(Element parent, String key, JsonNode value, int depth) throws IOException {
        var document = parent.getOwnerDocument();
        Element child = document.createElement(XmlNames.encode(document, key));
        parent.appendChild(child);
        writeElement(child, value, depth + 1);
    }

    private String text(JsonNode value) throws IOException {
        if (value.isContainerNode()) {
            throw new IOException("Текст та атрибути XML повинні містити прості значення.");
        }
        String text = value.asText("");
        if (INVALID_CHAR.matcher(text).find()) {
            throw new IOException("Текст містить символ, заборонений у XML 1.0.");
        }
        return text;
    }
}
