package ua.converter.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.generator.JsonGenerator;
import ua.converter.parser.JsonParser;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonFormatTest {
    private final JsonParser parser = new JsonParser();

    @Test
    void preservesNestedValuesAndEscapesSpecialCharacters() throws IOException {
        String input = """
                {"city":"Київ","active":true,"items":[null,{"id":123456789012345678901,"note":"a\\nb\\"c"}]}
                """;
        JsonNode data = parser.parse(new StringReader(input));
        JsonNode expected = new ObjectMapper().readTree(input);
        assertEquals(expected, data);

        StringWriter output = new StringWriter();
        new JsonGenerator().generate(data, output);
        assertEquals(expected, parser.parse(new StringReader(output.toString())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "{", "[1,]", "{} {}", "{\"id\":1,\"id\":2}"})
    void rejectsEmptyMalformedOrAmbiguousInput(String input) {
        assertThrows(IOException.class, () -> parser.parse(new StringReader(input)));
    }
}
