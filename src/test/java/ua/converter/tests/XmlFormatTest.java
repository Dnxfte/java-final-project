package ua.converter.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.generator.XmlGenerator;
import ua.converter.parser.XmlParser;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XmlFormatTest {
    private final ObjectMapper json = new ObjectMapper();
    private final XmlParser parser = new XmlParser();
    private final XmlGenerator generator = new XmlGenerator();

    @Test
    void readsRepeatedElementsAttributesAndText() throws IOException {
        String xml = """
                <catalog>
                    <item id="01">Хліб &amp; масло</item>
                    <item id="02">Вода</item>
                </catalog>
                """;
        assertEquals(json.readTree("""
                {"item":[{"@id":"01","#text":"Хліб & масло"},{"@id":"02","#text":"Вода"}]}
                """), parser.parse(new StringReader(xml)));
    }

    @Test
    void roundTripsSpecialCharactersAndKeysThatAreInvalidTagNames() throws IOException {
        JsonNode data = json.readTree("""
                {"@lang":"uk","First name":"Оля","2025":"2 < 3 & 4 > 1","tag":["A","B"]}
                """);
        StringWriter output = new StringWriter();
        generator.generate(data, output);
        assertEquals(data, parser.parse(new StringReader(output.toString())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"#text\":\"Ім’я\"}", "{\"id\":\"7\",\"#text\":\"Ім’я\"}",
            "{\"@id\":\"7\",\"#text\":\"Ім’я\"}"})
    void preservesTextFieldsAlongsideAttributesOrRegularColumns(String input) throws IOException {
        JsonNode data = json.readTree(input);
        StringWriter output = new StringWriter();
        generator.generate(data, output);
        assertEquals(data, parser.parse(new StringReader(output.toString())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "[{\"id\":\"1\"}]", "[{\"id\":\"1\"},{\"id\":\"2\"}]"})
    void preservesRowArraysRegardlessOfLength(String input) throws IOException {
        JsonNode data = json.readTree(input);
        StringWriter output = new StringWriter();
        generator.generate(data, output);
        assertEquals(data, parser.parse(new StringReader(output.toString())));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "<a></b>", "<a>text<b/></a>",
            "<!DOCTYPE a [<!ENTITY x 'unsafe'>]><a>&x;</a>"
    })
    void rejectsMalformedMixedOrUnsafeXml(String xml) {
        assertThrows(IOException.class, () -> parser.parse(new StringReader(xml)));
    }

    @Test
    void rejectsCharactersForbiddenInXml() {
        JsonNode data = json.createObjectNode().put("invalid", "\u0001");
        assertThrows(IOException.class, () -> generator.generate(data, new StringWriter()));
    }
}
