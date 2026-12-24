package ua.converter.tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class JarIT {
    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"json,csv", "json,xml", "csv,json", "csv,xml", "xml,json", "xml,csv"})
    void convertsExamplesWithOnlyThePackagedJar(String source, String target, @TempDir Path directory)
            throws Exception {
        Path examples = Path.of("examples").toAbsolutePath();
        String file = source.equals("csv") ? "people-no-header.csv" : "people." + source;
        Path output = directory.resolve("converted." + target);
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        var command = new ArrayList<>(List.of(java.toString(), "-jar", System.getProperty("converter.jar"),
                "--input", examples.resolve(file).toString(), "--output", output.toString()));
        if (source.equals("csv")) {
            command.addAll(List.of("--csv-mapping", "id,name,city"));
        }

        Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("Запуск JAR перевищив 20 секунд.");
        }
        assertEquals(0, process.exitValue(), new String(process.getInputStream().readAllBytes()));

        switch (target) {
            case "json" -> {
                ObjectMapper json = new ObjectMapper();
                var expected = json.readTree(examples.resolve("people.json").toFile());
                var actual = json.readTree(output.toFile());
                assertEquals(expected, source.equals("xml") ? actual.get("person") : actual);
            }
            case "csv" -> assertEquals("id,name,city\n" + Files.readString(examples.resolve("people-no-header.csv")),
                    Files.readString(output));
            case "xml" -> {
                var builder = DocumentBuilderFactory.newDefaultInstance().newDocumentBuilder();
                Element root = builder.parse(output.toFile()).getDocumentElement();
                assertEquals("rows", root.getTagName());
                var rows = root.getElementsByTagName("row");
                assertEquals(2, rows.getLength());
                assertEquals("001", root.getElementsByTagName("id").item(0).getTextContent());
                assertEquals("Олена", root.getElementsByTagName("name").item(0).getTextContent());
                assertEquals("Львів", root.getElementsByTagName("city").item(1).getTextContent());
            }
            default -> fail("Невідомий формат " + target);
        }
    }
}
