package ua.converter.utils;

import com.fasterxml.jackson.databind.JsonNode;
import ua.converter.generator.FileGenerator;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConversionFiles {
    private ConversionFiles() {
    }

    public static void validate(Path input, Path output) throws IOException {
        if (Files.notExists(input)) {
            throw new IOException("Вхідний файл «" + input + "» не знайдено.");
        }
        if (!Files.isRegularFile(input) || !Files.isReadable(input)) {
            throw new IOException("Не вдалося прочитати файл «" + input + "».");
        }
        Path directory = output.toAbsolutePath().getParent();
        if (directory == null || !Files.isDirectory(directory) || !Files.isWritable(directory)) {
            throw new IOException("Перевірте, чи існує папка для «" + output + "» і чи дозволено в неї запис.");
        }
        if (Files.exists(output)) {
            if (Files.isSameFile(input, output)) {
                throw new IOException("Вхідний та вихідний шляхи вказують на той самий файл.");
            }
            if (!Files.isRegularFile(output) || !Files.isWritable(output)) {
                throw new IOException("Не вдалося записати файл «" + output + "».");
            }
        }
    }

    public static void write(Path output, FileGenerator generator, JsonNode data) throws IOException {
        Path temp = Files.createTempFile(output.toAbsolutePath().getParent(), ".converter-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temp)) {
                generator.generate(data, writer);
            }
            try {
                Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, output, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
