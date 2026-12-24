package ua.converter.generator;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.Writer;

@FunctionalInterface
public interface FileGenerator {
    void generate(JsonNode data, Writer output) throws IOException;
}
