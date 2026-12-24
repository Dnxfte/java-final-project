package ua.converter.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.FileConverter;
import ua.converter.generator.FileGenerator;
import ua.converter.utils.ConversionFiles;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileConverterTest {
    @TempDir
    Path directory;

    private final FileConverter converter = new FileConverter();

    @Test
    void replacesExistingOutputOnlyOnSuccess() throws IOException {
        Path input = Files.writeString(directory.resolve("дані.v2.JSON"), "\uFEFF{\"id\":1}");
        Path output = Files.writeString(directory.resolve("result.CsV"), "old");
        converter.convert(input, output, List.of());
        assertEquals("id\n1\n", Files.readString(output));
    }

    @Test
    void keepsOutputAndCleansUpAfterPartialWrite() throws IOException {
        Path output = Files.writeString(directory.resolve("result.csv"), "old");
        JsonNode data = new ObjectMapper().readTree("[{\"id\":1}]");
        FileGenerator generator = mock(FileGenerator.class);
        IOException failure = new IOException("Диск заповнений");
        doAnswer(call -> {
            Writer writer = call.getArgument(1);
            writer.write("partial");
            throw failure;
        }).when(generator).generate(eq(data), any(Writer.class));

        assertSame(failure, assertThrows(IOException.class, () -> ConversionFiles.write(output, generator, data)));
        assertEquals("old", Files.readString(output));
        try (var files = Files.list(directory)) {
            assertEquals(List.of(output), files.toList());
        }
    }

    @Test
    void rejectsMissingInputAndDirectoryAsInput() throws IOException {
        Path input = directory.resolve("missing.json");
        Path output = directory.resolve("out.csv");
        assertThrows(IOException.class, () -> converter.convert(input, output, List.of()));
        Files.createDirectory(input);
        assertThrows(IOException.class, () -> converter.convert(input, output, List.of()));
        assertFalse(Files.exists(output));
    }

    @Test
    void rejectsMissingOutputDirectory() throws IOException {
        Path input = Files.writeString(directory.resolve("in.json"), "{\"id\":1}");
        Path output = directory.resolve("missing/result.csv");
        assertThrows(IOException.class, () -> converter.convert(input, output, List.of()));
        assertFalse(Files.exists(output));
    }

    @ParameterizedTest
    @ValueSource(strings = {"output", "out.txt", "out.JSON"})
    void rejectsUnknownOrSameFormat(String name) throws IOException {
        Path input = Files.writeString(directory.resolve("in.json"), "{}");
        Path output = directory.resolve(name);
        assertThrows(IllegalArgumentException.class, () -> converter.convert(input, output, List.of()));
        assertFalse(Files.exists(output));
    }

    @Test
    void rejectsMappingForNonCsvInput() throws IOException {
        Path input = Files.writeString(directory.resolve("in.json"), "{}");
        assertThrows(IllegalArgumentException.class,
                () -> converter.convert(input, directory.resolve("out.csv"), List.of("id")));
    }
}
