package ua.converter.conversion;

import com.fasterxml.jackson.databind.JsonNode;
import ua.converter.utils.FileFormat;

@FunctionalInterface
public interface ConversionStrategy {
    JsonNode transform(JsonNode data);

    static ConversionStrategy forFormats(FileFormat source, FileFormat target) {
        if (target == FileFormat.CSV) {
            return new CsvRowsStrategy(source);
        }
        // JSON and XML generators both accept a structured document.
        return data -> data;
    }
}
