package ua.converter.parser;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.json.JsonMapper;
import ua.converter.utils.TextInput;

import java.io.IOException;
import java.io.Reader;

public final class JsonParser implements FileParser {
    private static final ObjectReader READER = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .build().reader();

    @Override
    public JsonNode parse(Reader input) throws IOException {
        try {
            JsonNode data = READER.readTree(TextInput.withoutBom(input));
            if (data == null || data.isMissingNode()) {
                throw new IOException("JSON-файл порожній.");
            }
            return data;
        } catch (JsonProcessingException e) {
            JsonLocation location = e.getLocation();
            String position = location == null ? "" : ", рядок " + location.getLineNr()
                    + ", стовпець " + location.getColumnNr();
            throw new IOException("Некоректний JSON" + position
                    + ". Перевірте синтаксис і унікальність ключів.", e);
        }
    }
}
