package ua.converter.factory;

import ua.converter.generator.JsonGenerator;
import ua.converter.parser.JsonParser;

final class JsonFactory implements FormatFactory {
    @Override
    public JsonParser createParser() {
        return new JsonParser();
    }

    @Override
    public JsonGenerator createGenerator() {
        return new JsonGenerator();
    }
}
