package ua.converter.factory;

import ua.converter.generator.XmlGenerator;
import ua.converter.parser.XmlParser;

final class XmlFactory implements FormatFactory {
    @Override
    public XmlParser createParser() {
        return new XmlParser();
    }

    @Override
    public XmlGenerator createGenerator() {
        return new XmlGenerator();
    }
}
