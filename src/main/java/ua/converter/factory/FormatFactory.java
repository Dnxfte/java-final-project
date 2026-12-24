package ua.converter.factory;

import ua.converter.generator.FileGenerator;
import ua.converter.parser.FileParser;
import ua.converter.utils.FileFormat;

import java.util.List;

public interface FormatFactory {
    FileParser createParser();

    FileGenerator createGenerator();

    static FormatFactory forFormat(FileFormat format, List<String> csvMapping) {
        return switch (format) {
            case JSON -> new JsonFactory();
            case XML -> new XmlFactory();
            case CSV -> new CsvFactory(csvMapping);
        };
    }
}
