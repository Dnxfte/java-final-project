package ua.converter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import ua.converter.generator.CsvGenerator;
import ua.converter.generator.FileGenerator;
import ua.converter.generator.JsonGenerator;
import ua.converter.generator.XmlGenerator;
import ua.converter.parser.CsvParser;
import ua.converter.parser.FileParser;
import ua.converter.parser.JsonParser;
import ua.converter.parser.XmlParser;
import ua.converter.utils.FileFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class FileConverter {
    public void convert(Path input, Path output, List<String> mapping) throws IOException {
        FileFormat source = FileFormat.from(input);
        FileFormat target = FileFormat.from(output);
        if (source == target) {
            throw new IllegalArgumentException("Виберіть різні формати для вхідного та вихідного файлів.");
        }
        FileParser parser = switch (source) {
            case JSON -> new JsonParser();
            case CSV -> new CsvParser(mapping);
            case XML -> new XmlParser();
        };
        FileGenerator generator = switch (target) {
            case JSON -> new JsonGenerator();
            case CSV -> new CsvGenerator();
            case XML -> new XmlGenerator();
        };

        JsonNode data;
        try (var reader = Files.newBufferedReader(input)) {
            data = parser.parse(reader);
        }
        if (target == FileFormat.CSV) {
            data = asRows(data, source);
        }
        try (var writer = Files.newBufferedWriter(output)) {
            generator.generate(data, writer);
        }
    }

    private JsonNode asRows(JsonNode data, FileFormat source) {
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
