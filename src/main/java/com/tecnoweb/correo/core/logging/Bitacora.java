package com.tecnoweb.correo.core.logging;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Bitacora {

    private static final int BOX_WIDTH = 62;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final String ACCESS_LOG_FILE_NAME = "access.log";
    private static final String ERROR_LOG_FILE_NAME = "error.log";

    private static boolean useColors = true;
    private static volatile EscritorArchivoLog accessLogFile;
    private static volatile EscritorArchivoLog errorLogFile;
    private static final Map<String, Long> counters = new ConcurrentHashMap<>();

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String BLUE = "\u001B[94m";
    private static final String GREEN = "\u001B[92m";
    private static final String YELLOW = "\u001B[93m";
    private static final String RED = "\u001B[91m";
    private static final String GRAY = "\u001B[37m";
    private static final String CYAN = "\u001B[96m";
    private static final String MAGENTA = "\u001B[95m";
    private static final String WHITE = "\u001B[97m";
    private static final String BG_BLUE = "\u001B[44m";
    private static final String BG_GREEN = "\u001B[42m";
    private static final String BG_YELLOW = "\u001B[43m";
    private static final String BG_RED = "\u001B[41m";

    private Bitacora() {
    }

    public static void configurar(boolean colors) {
        useColors = colors;
    }

    /**
     * Also writes the log lines shown in the console inside {@code directory}: errors (with stack
     * trace) go to {@code error.log}, everything else (processed mail, executed commands, warnings)
     * to {@code access.log}. Pass {@code null} to disable file logging.
     */
    public static void configurarLogEnArchivo(Path directory) {
        accessLogFile = directory == null ? null : new EscritorArchivoLog(directory.resolve(ACCESS_LOG_FILE_NAME));
        errorLogFile = directory == null ? null : new EscritorArchivoLog(directory.resolve(ERROR_LOG_FILE_NAME));
    }

    public static void informar(String service, String message) {
        imprimirLogServicio(service, message, BLUE, "INFO", null);
    }

    public static void exito(String service, String message) {
        imprimirLogServicio(service, message, GREEN, "SUCCESS", null);
    }

    public static void advertir(String service, String message) {
        imprimirLogServicio(service, message, YELLOW, "WARNING", null);
    }

    public static void error(String service, String message) {
        imprimirLogServicio(service, message, RED, "ERROR", null);
    }

    /** Like {@link #error(String, String)}; the full stack trace goes to {@code error.log}. */
    public static void error(String service, String message, Throwable cause) {
        imprimirLogServicio(service, message, RED, "ERROR", cause);
    }

    public static void depurar(String service, String message) {
        imprimirLogServicio(service, message, GRAY, "DEBUG", null);
    }

    private static void imprimirLogServicio(String service, String message, String color, String label, Throwable cause) {
        escribirEnArchivo(service, message, label, cause);
        if (!useColors) {
            System.out.println("[" + label + "] " + service + " - " + message);
            return;
        }
        String timestamp = LocalDateTime.now().format(TIME_FORMAT);
        String logLine = "  " + color + "[ " + BOLD + label + RESET + color + " ] " + RESET +
            WHITE + timestamp + " " + RESET +
            CYAN + service + " " + RESET +
            GRAY + message + RESET;
        System.out.println(logLine);
    }

    private static void escribirEnArchivo(String service, String message, String label, Throwable cause) {
        EscritorArchivoLog target = "ERROR".equals(label) ? errorLogFile : accessLogFile;
        if (target == null) {
            return;
        }
        StringBuilder entry = new StringBuilder()
                .append(LocalDateTime.now().format(FILE_TIME_FORMAT))
                .append(" [").append(label).append("] ")
                .append(service).append(" - ")
                .append(unaLinea(message));
        if (cause != null) {
            entry.append(System.lineSeparator()).append(trazaDe(cause));
        }
        target.write(entry.toString());
    }

    /** Collapses line breaks so text coming from an email cannot forge extra log entries. */
    private static String unaLinea(String text) {
        return text == null ? "" : text.replaceAll("[\\r\\n]+", " ");
    }

    private static String trazaDe(Throwable cause) {
        StringWriter writer = new StringWriter();
        cause.printStackTrace(new PrintWriter(writer));
        return writer.toString().stripTrailing();
    }

    public static void caja(String title, Map<String, String> data) {
        String timestamp = LocalDateTime.now().format(TIME_FORMAT);

        if (useColors) {
            String border = CYAN;
            System.out.println();
            System.out.println(border + "┌" + "─".repeat(BOX_WIDTH) + "┐" + RESET);
            System.out.println(border + "│" + RESET + " " + BOLD + timestamp + "  " + WHITE + title + RESET +
                " ".repeat(Math.max(0, BOX_WIDTH - 2 - timestamp.length() - title.length() - 3)) +
                border + "│" + RESET);
            System.out.println(border + "├" + "─".repeat(BOX_WIDTH) + "┤" + RESET);

            for (Map.Entry<String, String> entry : data.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                int keyWidth = 14;
                int maxValueWidth = BOX_WIDTH - 2 - keyWidth - 4;

                String k = key.length() > keyWidth ? key.substring(0, keyWidth) : key;
                String v = value.length() > maxValueWidth ? value.substring(0, maxValueWidth - 3) + "..." : value;

                System.out.println(border + "│" + RESET + "  " + CYAN + k + ":" + RESET +
                    " ".repeat(Math.max(0, keyWidth - k.length())) +
                    GRAY + v + RESET +
                    " ".repeat(Math.max(0, maxValueWidth - v.length())) +
                    " " + border + "│" + RESET);
            }
            System.out.println(border + "└" + "─".repeat(BOX_WIDTH) + "┘" + RESET);
        } else {
            System.out.println();
            System.out.println("┌" + "─".repeat(BOX_WIDTH) + "┐");
            System.out.println("│ " + timestamp + "  " + title + " ".repeat(Math.max(0, BOX_WIDTH - 2 - timestamp.length() - title.length() - 3)) + "│");
            System.out.println("├" + "─".repeat(BOX_WIDTH) + "┤");
            for (Map.Entry<String, String> entry : data.entrySet()) {
                int keyWidth = 14;
                int maxValueWidth = BOX_WIDTH - 2 - keyWidth - 4;
                String k = entry.getKey();
                String v = entry.getValue().length() > maxValueWidth ? entry.getValue().substring(0, maxValueWidth - 3) + "..." : entry.getValue();
                System.out.println("│  " + k + ":" + " ".repeat(keyWidth - k.length()) + v + " ".repeat(Math.max(0, maxValueWidth - v.length())) + "│");
            }
            System.out.println("└" + "─".repeat(BOX_WIDTH) + "┘");
        }
    }

    public static void cajaInicio(String title) {
        informar("LOG", title);
    }

    public static void cajaLinea(String key, String value) {
        informar("LOG", key + ": " + value);
    }

    public static void cajaFin(String estado, String message) {
        String normalizedStatus = estado == null ? "INFO" : estado.toUpperCase();
        switch (normalizedStatus) {
            case "SUCCESS" -> exito("LOG", message);
            case "WARNING" -> advertir("LOG", message);
            case "ERROR" -> error("LOG", message);
            default -> informar("LOG", message);
        }
    }

    public static void incrementarContador(String key) {
        counters.merge(key, 1L, Long::sum);
    }

    public static long getContador(String key) {
        return counters.getOrDefault(key, 0L);
    }

    public static void reiniciarContadores() {
        counters.clear();
    }

    private static String getColorBorde(String title) {
        if (title.contains("SISTEMA")) return CYAN;
        if (title.contains("DATABASE")) return GREEN;
        if (title.contains("POP3")) return BLUE;
        if (title.contains("SMTP")) return MAGENTA;
        if (title.contains("MONITOR")) return YELLOW;
        if (title.contains("ERROR")) return RED;
        return CYAN;
    }

    private static String getColorEstado(String estado) {
        return switch (estado.toUpperCase()) {
            case "INFO" -> BLUE;
            case "SUCCESS" -> GREEN;
            case "WARNING" -> YELLOW;
            case "ERROR" -> RED;
            default -> GRAY;
        };
    }

    private static String rellenarDerecha(String s, int length) {
        if (s == null) s = "";
        if (s.length() >= length) return s.substring(0, length);
        return s + " ".repeat(length - s.length());
    }

    private static String truncar(String s, int length) {
        if (s == null) return "";
        if (s.length() <= length) return s;
        return s.substring(0, Math.max(0, length - 3)) + "...";
    }
}
