package ua.converter.utils;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;

public final class TextInput {
    private TextInput() {
    }

    public static Reader withoutBom(Reader input) throws IOException {
        var reader = new PushbackReader(input) {
            @Override
            public void close() {
                // Some parsers close their readers, but the caller owns the underlying stream.
            }
        };
        int first = reader.read();
        if (first != -1 && first != '\uFEFF') {
            reader.unread(first);
        }
        return reader;
    }
}
