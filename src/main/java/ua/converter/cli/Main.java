package ua.converter.cli;

import ua.converter.FileConverter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileSystemException;

public final class Main {
    private static final String USAGE = """
            java -jar file-converter.jar --input <файл> --output <файл> [--csv-mapping "id,name"]
              -input,       --input        Вхідний файл JSON, XML або CSV
              -output,      --output       Вихідний файл іншого формату
              -csv-mapping, --csv-mapping  Назви колонок через кому для CSV без заголовка
              -h,           --help         Показати довідку
            """;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
            out.print(USAGE);
            return 0;
        }
        try {
            CliArguments options = CliArguments.parse(args);
            new FileConverter().convert(options.input(), options.output(), options.csvMapping());
            out.println("Створено файл «" + options.output() + "».");
            return 0;
        } catch (IllegalArgumentException e) {
            err.println("Помилка. " + e.getMessage());
            err.print(USAGE);
            return 2;
        } catch (CharacterCodingException e) {
            err.println("Помилка кодування. Збережіть вхідний файл у UTF-8.");
            return 1;
        } catch (FileSystemException e) {
            err.println("Помилка роботи з файлом. Перевірте шляхи та права доступу.");
            return 1;
        } catch (IOException e) {
            err.println("Помилка. " + e.getMessage());
            return 1;
        }
    }
}
