package ua.converter.conversion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import ua.converter.utils.FileFormat;

record CsvRowsStrategy(FileFormat source) implements ConversionStrategy {
    @Override
    public JsonNode transform(JsonNode data) {
        String scalarColumn = "value";
        // A collection such as <people><person>...</person></people> has one wrapper field.
        if (source == FileFormat.XML && data.isObject() && data.size() == 1) {
            var field = data.properties().iterator().next();
            if (field.getValue().isContainerNode()) {
                scalarColumn = field.getKey();
                data = field.getValue();
            }
        }
        ArrayNode rows = JsonNodeFactory.instance.arrayNode();
        if (data.isArray()) {
            for (JsonNode item : data) {
                addRow(rows, item, scalarColumn);
            }
        } else {
            addRow(rows, data, scalarColumn);
        }
        return rows;
    }

    private void addRow(ArrayNode rows, JsonNode value, String scalarColumn) {
        if (value.isObject()) {
            rows.add(value);
        } else {
            rows.addObject().set(scalarColumn, value);
        }
    }
}
