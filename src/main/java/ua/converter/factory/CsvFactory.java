package ua.converter.factory;

import ua.converter.generator.CsvGenerator;
import ua.converter.parser.CsvParser;

import java.util.List;

record CsvFactory(List<String> mapping) implements FormatFactory {
    @Override
    public CsvParser createParser() {
        return new CsvParser(mapping);
    }

    @Override
    public CsvGenerator createGenerator() {
        return new CsvGenerator();
    }
}
