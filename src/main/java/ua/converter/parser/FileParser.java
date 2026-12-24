package ua.converter.parser;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.Reader;

@FunctionalInterface
public interface FileParser {
    JsonNode parse(Reader input) throws IOException;
}
