package ua.converter.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.RFC4180Parser;
import com.opencsv.exceptions.CsvMalformedLineException;
import com.opencsv.exceptions.CsvValidationException;
import com.opencsv.validators.LineValidator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CsvParser implements FileParser {
    private final List<String> mapping;

    public CsvParser(List<String> mapping) {
        this.mapping = List.copyOf(mapping);
    }

    @Override
    public JsonNode parse(Reader input) throws IOException {
        BufferedReader reader = new BufferedReader(input);
        reader.mark(1);
        if (reader.read() != '\uFEFF') {
            reader.reset();
        }
        CSVReader csv = new CSVReaderBuilder(reader)
                .withCSVParser(new RFC4180Parser())
                .withLineValidator(new QuoteValidator())
                .withVerifyReader(false)
                .build();
        try {
            String[] columns = mapping.isEmpty() ? csv.readNext() : mapping.toArray(String[]::new);
            validateColumns(columns);
            ArrayNode rows = JsonNodeFactory.instance.arrayNode();
            String[] fields;
            while ((fields = csv.readNext()) != null) {
                if (fields.length != columns.length) {
                    throw new IOException("У рядку %d CSV очікувалося %d стовпців, отримано %d."
                            .formatted(csv.getLinesRead(), columns.length, fields.length));
                }
                ObjectNode row = rows.addObject();
                for (int i = 0; i < columns.length; i++) {
                    row.put(columns[i], fields[i]);
                }
            }
            if (rows.isEmpty()) {
                throw new IOException("CSV не містить рядків із даними.");
            }
            return rows;
        } catch (CsvMalformedLineException | CsvValidationException e) {
            throw new IOException("Перевірте лапки в CSV біля рядка " + csv.getLinesRead() + ".", e);
        }
    }

    private static void validateColumns(String[] columns) throws IOException {
        if (columns == null) {
            throw new IOException("CSV-файл порожній.");
        }
        Set<String> names = new HashSet<>();
        for (String column : columns) {
            if (column.isBlank() || !names.add(column)) {
                throw new IOException("Назви стовпців CSV мають бути непорожніми й унікальними.");
            }
        }
    }

    // OpenCSV accepts misplaced quotes in unquoted fields. A quoted field may span lines.
    private static final class QuoteValidator implements LineValidator {
        private boolean quoted;

        @Override
        public boolean isValid(String line) {
            if (line == null) {
                return !quoted;
            }
            for (int i = 0; i < line.length(); i++) {
                if (line.charAt(i) != '"') {
                    continue;
                }
                if (!quoted && i > 0 && line.charAt(i - 1) != ',') {
                    return false;
                }
                if (quoted && i + 1 < line.length()) {
                    char next = line.charAt(i + 1);
                    if (next == '"') {
                        i++;
                        continue;
                    }
                    if (next != ',') {
                        return false;
                    }
                }
                quoted = !quoted;
            }
            return true;
        }

        @Override
        public void validate(String line) throws CsvValidationException {
            if (!isValid(line)) {
                throw new CsvValidationException("Некоректні лапки в CSV.");
            }
        }
    }
}
