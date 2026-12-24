package ua.converter.generator;

import com.fasterxml.jackson.core.StreamWriteFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.Writer;

public final class JsonGenerator implements FileGenerator {
    private static final ObjectWriter WRITER = JsonMapper.builder()
            .disable(StreamWriteFeature.AUTO_CLOSE_TARGET)
            .build().writerWithDefaultPrettyPrinter();

    @Override
    public void generate(JsonNode data, Writer output) throws IOException {
        WRITER.writeValue(output, data);
        output.write(System.lineSeparator());
    }
}
