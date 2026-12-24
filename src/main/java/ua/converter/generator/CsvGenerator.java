package ua.converter.generator;

import com.fasterxml.jackson.databind.JsonNode;
import com.opencsv.CSVWriter;

import java.io.IOException;
import java.io.Writer;
import java.util.LinkedHashSet;
import java.util.Set;

public final class CsvGenerator implements FileGenerator {
    @Override
    public void generate(JsonNode data, Writer output) throws IOException {
        if (!data.isArray() || data.isEmpty()) {
            throw new IOException("Для CSV потрібен непорожній масив об’єктів.");
        }
        Set<String> names = new LinkedHashSet<>();
        for (JsonNode row : data) {
            if (!row.isObject()) {
                throw new IOException("Кожен рядок CSV має бути об’єктом.");
            }
            row.fieldNames().forEachRemaining(names::add);
        }
        if (names.isEmpty() || names.stream().anyMatch(String::isBlank)) {
            throw new IOException("Для CSV потрібні стовпці з непорожніми назвами.");
        }

        CSVWriter csv = new CSVWriter(output);
        String[] columns = names.toArray(String[]::new);
        csv.writeNext(columns, false);
        for (JsonNode row : data) {
            String[] fields = new String[columns.length];
            for (int i = 0; i < columns.length; i++) {
                JsonNode value = row.path(columns[i]);
                fields[i] = value.isContainerNode() ? value.toString() : value.asText("");
            }
            csv.writeNext(fields, false);
        }
        if (csv.checkError()) {
            throw new IOException("Не вдалося записати CSV-файл.", csv.getException());
        }
    }
}
