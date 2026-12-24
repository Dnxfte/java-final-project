package ua.converter;

import com.fasterxml.jackson.databind.JsonNode;
import ua.converter.conversion.ConversionStrategy;
import ua.converter.factory.FormatFactory;
import ua.converter.generator.FileGenerator;
import ua.converter.parser.FileParser;
import ua.converter.utils.ConversionFiles;
import ua.converter.utils.FileFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class FileConverter {
    public void convert(Path input, Path output, List<String> mapping) throws IOException {
        FileFormat source = FileFormat.from(input);
        FileFormat target = FileFormat.from(output);
        if (source == target) {
            throw new IllegalArgumentException("Виберіть різні формати для вхідного та вихідного файлів.");
        }
        if (!mapping.isEmpty() && source != FileFormat.CSV) {
            throw new IllegalArgumentException("--csv-mapping можна вказати лише для вхідного CSV.");
        }
        ConversionFiles.validate(input, output);

        FileParser parser = FormatFactory.forFormat(source, mapping).createParser();
        FileGenerator generator = FormatFactory.forFormat(target, List.of()).createGenerator();
        ConversionStrategy strategy = ConversionStrategy.forFormats(source, target);
        JsonNode data;
        try (var reader = Files.newBufferedReader(input)) {
            data = parser.parse(reader);
        }
        ConversionFiles.write(output, generator, strategy.transform(data));
    }
}
