package ua.converter.cli;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record CliArguments(Path input, Path output, List<String> csvMapping) {
    public static CliArguments parse(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String key = switch (args[i]) {
                case "--input", "-input" -> "input";
                case "--output", "-output" -> "output";
                case "--csv-mapping", "-csv-mapping" -> "csv-mapping";
                default -> throw new IllegalArgumentException("Невідомий параметр " + args[i]);
            };
            if (i + 1 == args.length || args[i + 1].isBlank() || args[i + 1].startsWith("-")) {
                throw new IllegalArgumentException("Вкажіть значення для --" + key);
            }
            if (options.put(key, args[i + 1]) != null) {
                throw new IllegalArgumentException("Параметр --" + key + " вказано двічі");
            }
        }
        if (!options.containsKey("input") || !options.containsKey("output")) {
            throw new IllegalArgumentException("Потрібно вказати --input і --output");
        }
        List<String> mapping = options.containsKey("csv-mapping")
                ? Arrays.stream(options.get("csv-mapping").split(",", -1)).map(String::strip).toList()
                : List.of();
        return new CliArguments(Path.of(options.get("input")), Path.of(options.get("output")), mapping);
    }
}
