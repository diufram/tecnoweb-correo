package com.tecnoweb.correo.shared.infra.logging;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AppLogger {

    private static final int BOX_WIDTH = 62;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final String ACCESS_LOG_NAME = "access.log";
    private static final String ERROR_LOG_NAME = "error.log";

    private static boolean useColors = true;
    private static volatile FileLogWriter accessLog;
    private static volatile FileLogWriter errorLog;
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

    private AppLogger() {
    }

    public static void configure(boolean colors) {
        useColors = colors;
    }

    /**
     * Also writes the logs to files inside {@code directory}: {@code access.log} (INFO, SUCCESS, DEBUG)
     * and {@code error.log} (WARNING, ERROR). Pass {@code null} to disable file logging.
     */
    public static void configureFileLogging(Path directory) {
        if (directory == null) {
            accessLog = null;
            errorLog = null;
            return;
        }
        accessLog = new FileLogWriter(directory.resolve(ACCESS_LOG_NAME));
        errorLog = new FileLogWriter(directory.resolve(ERROR_LOG_NAME));
    }

    public static void info(String service, String message) {
        printServiceLog(service, message, BLUE, "INFO", null);
    }

    public static void success(String service, String message) {
        printServiceLog(service, message, GREEN, "SUCCESS", null);
    }

    public static void warning(String service, String message) {
        printServiceLog(service, message, YELLOW, "WARNING", null);
    }

    public static void error(String service, String message) {
        printServiceLog(service, message, RED, "ERROR", null);
    }

    /** Like {@link #error(String, String)}; the full stack trace goes to {@code error.log}. */
    public static void error(String service, String message, Throwable cause) {
        printServiceLog(service, message, RED, "ERROR", cause);
    }

    public static void debug(String service, String message) {
        printServiceLog(service, message, GRAY, "DEBUG", null);
    }

    private static void printServiceLog(String service, String message, String color, String label, Throwable cause) {
        writeToFile(service, message, label, cause);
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

    private static void writeToFile(String service, String message, String label, Throwable cause) {
        boolean isProblem = "WARNING".equals(label) || "ERROR".equals(label);
        FileLogWriter target = isProblem ? errorLog : accessLog;
        if (target == null) {
            return;
        }
        StringBuilder entry = new StringBuilder()
                .append(LocalDateTime.now().format(FILE_TIME_FORMAT))
                .append(" [").append(label).append("] ")
                .append(service).append(" - ")
                .append(singleLine(message));
        if (cause != null) {
            entry.append(System.lineSeparator()).append(stackTraceOf(cause));
        }
        target.write(entry.toString());
    }

    /** Collapses line breaks so text coming from an email cannot forge extra log entries. */
    private static String singleLine(String text) {
        return text == null ? "" : text.replaceAll("[\\r\\n]+", " ");
    }

    private static String stackTraceOf(Throwable cause) {
        StringWriter writer = new StringWriter();
        cause.printStackTrace(new PrintWriter(writer));
        return writer.toString().stripTrailing();
    }

    public static void box(String title, Map<String, String> data) {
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

    public static void boxStart(String title) {
        info("LOG", title);
    }

    public static void boxLine(String key, String value) {
        info("LOG", key + ": " + value);
    }

    public static void boxEnd(String status, String message) {
        String normalizedStatus = status == null ? "INFO" : status.toUpperCase();
        switch (normalizedStatus) {
            case "SUCCESS" -> success("LOG", message);
            case "WARNING" -> warning("LOG", message);
            case "ERROR" -> error("LOG", message);
            default -> info("LOG", message);
        }
    }

    public static void incrementCounter(String key) {
        counters.merge(key, 1L, Long::sum);
    }

    public static long getCounter(String key) {
        return counters.getOrDefault(key, 0L);
    }

    public static void resetCounters() {
        counters.clear();
    }

    private static String getBorderColor(String title) {
        if (title.contains("SISTEMA")) return CYAN;
        if (title.contains("DATABASE")) return GREEN;
        if (title.contains("POP3")) return BLUE;
        if (title.contains("SMTP")) return MAGENTA;
        if (title.contains("MONITOR")) return YELLOW;
        if (title.contains("ERROR")) return RED;
        return CYAN;
    }

    private static String getStatusColor(String status) {
        return switch (status.toUpperCase()) {
            case "INFO" -> BLUE;
            case "SUCCESS" -> GREEN;
            case "WARNING" -> YELLOW;
            case "ERROR" -> RED;
            default -> GRAY;
        };
    }

    private static String padRight(String s, int length) {
        if (s == null) s = "";
        if (s.length() >= length) return s.substring(0, length);
        return s + " ".repeat(length - s.length());
    }

    private static String truncate(String s, int length) {
        if (s == null) return "";
        if (s.length() <= length) return s;
        return s.substring(0, Math.max(0, length - 3)) + "...";
    }
}
