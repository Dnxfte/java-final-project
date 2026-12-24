package ua.converter.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.conversion.ConversionStrategy;
import ua.converter.utils.FileFormat;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConversionStrategyTest {
    private final ObjectMapper json = new ObjectMapper();

    @ParameterizedTest
    @ValueSource(strings = {"""
            {"person":{"name":"Анна"}}
            """, """
            {"person":[{"name":"Анна"}]}
            """})
    void unwrapsXmlCollectionsEvenWithASingleRecord(String input) throws IOException {
        var strategy = ConversionStrategy.forFormats(FileFormat.XML, FileFormat.CSV);
        assertEquals(json.readTree("[{\"name\":\"Анна\"}]"), strategy.transform(json.readTree(input)));
    }

    @Test
    void retainsTheKeyOfRepeatedXmlLeaves() throws IOException {
        var strategy = ConversionStrategy.forFormats(FileFormat.XML, FileFormat.CSV);
        JsonNode data = json.readTree("{\"name\":[\"Оля\",\"Ганна\"]}");
        assertEquals(json.readTree("[{\"name\":\"Оля\"},{\"name\":\"Ганна\"}]"), strategy.transform(data));
    }

    @Test
    void treatsJsonObjectAsOneRowWithoutUnwrappingItsFields() throws IOException {
        JsonNode object = json.readTree("{\"person\":{\"name\":\"Анна\"}}");
        var strategy = ConversionStrategy.forFormats(FileFormat.JSON, FileFormat.CSV);
        assertEquals(json.createArrayNode().add(object), strategy.transform(object));
    }

    @Test
    void wrapsScalarArrayItemsForCsv() throws IOException {
        var strategy = ConversionStrategy.forFormats(FileFormat.JSON, FileFormat.CSV);
        JsonNode rows = strategy.transform(json.readTree("[7,true,null]"));
        assertEquals(json.readTree("""
                [{"value":7},{"value":true},{"value":null}]
                """), rows);
    }

    @Test
    void keepsNestedStructureForDocumentOutput() throws IOException {
        var strategy = ConversionStrategy.forFormats(FileFormat.XML, FileFormat.JSON);
        JsonNode input = json.readTree("{\"people\":[{\"id\":\"1\"},{\"id\":\"2\"}]}");
        assertEquals(input.deepCopy(), strategy.transform(input));
    }
}
