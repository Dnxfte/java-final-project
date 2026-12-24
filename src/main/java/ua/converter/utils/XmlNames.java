package ua.converter.utils;

import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Preserve arbitrary JSON keys and CSV headers that cannot be XML names. */
public final class XmlNames {
    private static final String PREFIX = "_key_";

    private XmlNames() {
    }

    public static String encode(Document document, String key) {
        if (!key.startsWith(PREFIX) && !key.contains(":") && !key.equals("xmlns")) {
            try {
                // Use the same XML name rules as the DOM writer, including Unicode.
                document.createElement(key);
                return key;
            } catch (DOMException ignored) {
                // Encode keys such as "First name" below.
            }
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(key.getBytes(StandardCharsets.UTF_8));
    }

    public static String decode(Node node) {
        String name = node.getNodeName();
        if (name.startsWith(PREFIX)) {
            try {
                byte[] bytes = Base64.getUrlDecoder().decode(name.substring(PREFIX.length()));
                String key = new String(bytes, StandardCharsets.UTF_8);
                if (encode(node.getOwnerDocument(), key).equals(name)) {
                    return key;
                }
            } catch (IllegalArgumentException ignored) {
                // Third-party XML names may start with the prefix without being encoded.
            }
        }
        return name;
    }
}
