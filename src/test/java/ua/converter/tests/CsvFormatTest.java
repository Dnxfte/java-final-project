package ua.converter.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.generator.CsvGenerator;
import ua.converter.parser.CsvParser;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CsvFormatTest {
    private final ObjectMapper json = new ObjectMapper();
    private final CsvParser parser = new CsvParser(List.of());
    private final CsvGenerator generator = new CsvGenerator();

    @Test
    void roundTripsQuotedFieldsWithCommasQuotesAndLineBreaks() throws IOException {
        String csv = "\uFEFFid,note\r\n007,\"Київ, \"\"центр\"\"\n2 поверх\"\r\n";
        JsonNode rows = parser.parse(new StringReader(csv));
        assertEquals("007", rows.at("/0/id").textValue());
        assertEquals("Київ, \"центр\"\n2 поверх", rows.at("/0/note").textValue());

        StringWriter output = new StringWriter();
        generator.generate(rows, output);
        assertEquals(rows, parser.parse(new StringReader(output.toString())));
    }

    @Test
    void mappingKeepsTheFirstRecordAndEmptyFields() throws IOException {
        CsvParser mapped = new CsvParser(List.of("id", "city"));
        JsonNode rows = mapped.parse(new StringReader("1,Львів\n2,"));
        assertEquals(json.readTree("""
                [{"id":"1","city":"Львів"},{"id":"2","city":""}]
                """), rows);
    }

    @Test
    void writesUnionOfColumnsInOrderAndSerializesNestedData() throws IOException {
        JsonNode rows = json.readTree("""
                [{"name":"Оля","id":1},{"id":2,"name":null,"tags":["a","b"]}]
                """);
        StringWriter output = new StringWriter();
        generator.generate(rows, output);
        assertEquals("name,id,tags", output.toString().lines().findFirst().orElseThrow());

        JsonNode result = parser.parse(new StringReader(output.toString()));
        assertEquals("", result.at("/0/tags").textValue());
        assertEquals("", result.at("/1/name").textValue());
        assertEquals("[\"a\",\"b\"]", result.at("/1/tags").textValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "id,id\n1,2", "id,\n1,2", "id,name\n1", "id\n1,2", "id\n\"unfinished", "id\nbad\"quote"})
    void rejectsMalformedRowsAndHeaders(String csv) {
        assertThrows(IOException.class, () -> parser.parse(new StringReader(csv)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "[1]", "[{}]"})
    void rejectsDataWithoutUsableColumns(String input) throws IOException {
        JsonNode rows = json.readTree(input);
        assertThrows(IOException.class, () -> generator.generate(rows, new StringWriter()));
    }

    @Test
    void leavesCallerWriterOpenAfterSuccessfulGeneration() throws IOException {
        Writer writer = mock(Writer.class);
        generator.generate(json.readTree("[{\"id\":1}]"), writer);
        verify(writer, never()).close();
    }

    @Test
    void detectsErrorsReportedByPrintWriter() throws IOException {
        PrintWriter writer = mock(PrintWriter.class);
        when(writer.checkError()).thenReturn(true);
        JsonNode rows = json.readTree("[{\"id\":1}]");
        assertThrows(IOException.class, () -> generator.generate(rows, writer));
        verify(writer, never()).close();
    }

    @Test
    void reportsWriterFailuresCapturedByOpenCsv() throws IOException {
        Writer writer = mock(Writer.class);
        IOException failure = new IOException("Диск заповнений");
        doThrow(failure).when(writer).write(anyString(), anyInt(), anyInt());
        JsonNode rows = json.readTree("[{\"id\":1}]");
        IOException thrown = assertThrows(IOException.class, () -> generator.generate(rows, writer));
        assertSame(failure, thrown.getCause());
        verify(writer, never()).close();
    }
}
