package ua.converter.utils;

import java.nio.file.Path;
import java.util.Locale;

public enum FileFormat {
    JSON, XML, CSV;

    public static FileFormat from(Path path) {
        String name = path.getFileName() == null ? "" : path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            String extension = name.substring(dot + 1).toUpperCase(Locale.ROOT);
            for (FileFormat format : values()) {
                if (format.name().equals(extension)) {
                    return format;
                }
            }
        }
        throw new IllegalArgumentException("Файл «" + path + "» повинен мати розширення .json, .xml або .csv.");
    }
}
