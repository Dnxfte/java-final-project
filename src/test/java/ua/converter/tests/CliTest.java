package ua.converter.tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ua.converter.cli.Main;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class CliTest {
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true, UTF_8), new PrintStream(err, true, UTF_8));
    }

    @Test
    void printsUsageOnRequest() {
        assertEquals(0, run("--help"));
        assertTrue(out.toString(UTF_8).contains("--csv-mapping"));
        assertEquals(0, err.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"--input", "--input --output a.csv", "--output b.json", "--other abc",
            "-input a.csv --input b.csv --output x.json"})
    void reportsBadArguments(String args) {
        assertEquals(2, run(args.split(" ")));
        assertTrue(err.toString(UTF_8).contains("--input"));
        assertEquals(0, out.size());
    }

    @Test
    void acceptsBothFlagStylesAndPathsWithSpaces(@TempDir Path directory) throws IOException {
        Path input = Files.writeString(directory.resolve("мої дані.csv"), "007,Софія\n");
        Path output = directory.resolve("новий файл.json");
        assertEquals(0, run("-csv-mapping", "id, name", "--output", output.toString(), "-input", input.toString()));
        ObjectMapper json = new ObjectMapper();
        assertEquals(json.readTree("[{\"id\":\"007\",\"name\":\"Софія\"}]"), json.readTree(output.toFile()));
        assertEquals(0, err.size());
    }

    @Test
    void reportsInvalidInputWithoutStackTrace(@TempDir Path directory) throws IOException {
        Path input = Files.writeString(directory.resolve("bad.json"), "{");
        Path output = directory.resolve("out.xml");
        assertEquals(1, run("--input", input.toString(), "--output", output.toString()));
        assertTrue(err.toString(UTF_8).contains("Некоректний JSON"));
        assertFalse(err.toString(UTF_8).contains("Exception"));
        assertFalse(Files.exists(output));
    }
}
