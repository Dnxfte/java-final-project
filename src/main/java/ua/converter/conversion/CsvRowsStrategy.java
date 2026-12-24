package ua.converter.conversion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import ua.converter.utils.FileFormat;

record CsvRowsStrategy(FileFormat source) implements ConversionStrategy {
    @Override
    public JsonNode transform(JsonNode data) {
        // A collection such as <people><person>...</person></people> has one wrapper field.
        if (source == FileFormat.XML && data.isObject() && data.size() == 1) {
            JsonNode child = data.elements().next();
            if (child.isContainerNode()) {
                data = child;
            }
        }
        ArrayNode rows = JsonNodeFactory.instance.arrayNode();
        if (data.isArray()) {
            for (JsonNode item : data) {
                addRow(rows, item);
            }
        } else {
            addRow(rows, data);
        }
        return rows;
    }

    private void addRow(ArrayNode rows, JsonNode value) {
        if (value.isObject()) {
            rows.add(value);
        } else {
            rows.addObject().set("value", value);
        }
    }
}
