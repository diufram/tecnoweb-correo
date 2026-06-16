package com.tecnoweb.correo.shared.infra.logging;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class AppLogger {

    private static final int BOX_WIDTH = 62;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static boolean useColors = true;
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

    public static void info(String service, String message) {
        printServiceLog(service, message, BLUE, "INFO");
    }

    public static void success(String service, String message) {
        printServiceLog(service, message, GREEN, "SUCCESS");
    }

    public static void warning(String service, String message) {
        printServiceLog(service, message, YELLOW, "WARNING");
    }

    public static void error(String service, String message) {
        printServiceLog(service, message, RED, "ERROR");
    }

    public static void debug(String service, String message) {
        printServiceLog(service, message, GRAY, "DEBUG");
    }

    private static void printServiceLog(String service, String message, String color, String label) {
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
        String timestamp = LocalDateTime.now().format(TIME_FORMAT);

        if (useColors) {
            String border = getBorderColor(title);
            System.out.println();
            System.out.println(border + "┌" + "─".repeat(BOX_WIDTH) + "┐" + RESET);
            System.out.println(border + "│" + RESET + " " + BOLD + WHITE + timestamp + RESET +
                "  " + WHITE + BOLD + title + RESET +
                " ".repeat(Math.max(0, BOX_WIDTH - 2 - timestamp.length() - title.length() - 3)) +
                border + "│" + RESET);
            System.out.println(border + "├" + "─".repeat(BOX_WIDTH) + "┤" + RESET);
        } else {
            System.out.println();
            System.out.println("┌" + "─".repeat(BOX_WIDTH) + "┐");
            System.out.println("│ " + timestamp + "  " + title + " ".repeat(Math.max(0, BOX_WIDTH - 2 - timestamp.length() - title.length() - 3)) + "│");
            System.out.println("├" + "─".repeat(BOX_WIDTH) + "┤");
        }
    }

    public static void boxLine(String key, String value) {
        if (useColors) {
            String border = CYAN;
            int keyWidth = 14;
            int maxValueWidth = BOX_WIDTH - 2 - keyWidth - 4;

            String k = key.length() > keyWidth ? key.substring(0, keyWidth) : key;
            String v = value.length() > maxValueWidth ? value.substring(0, maxValueWidth - 3) + "..." : value;

            System.out.println(border + "│" + RESET + "  " + CYAN + k + ":" + RESET +
                " ".repeat(Math.max(0, keyWidth - k.length())) +
                GRAY + v + RESET +
                " ".repeat(Math.max(0, maxValueWidth - v.length())) +
                " " + border + "│" + RESET);
        } else {
            int keyWidth = 14;
            int maxValueWidth = BOX_WIDTH - 2 - keyWidth - 4;
            String k = key.length() > keyWidth ? key.substring(0, keyWidth) : key;
            String v = value.length() > maxValueWidth ? value.substring(0, maxValueWidth - 3) + "..." : value;
            System.out.println("│  " + k + ":" + " ".repeat(keyWidth - k.length()) + v + " ".repeat(Math.max(0, maxValueWidth - v.length())) + "│");
        }
    }

    public static void boxEnd(String status, String message) {
        if (useColors) {
            String statusColor = getStatusColor(status);
            String border = getBorderColor(status);

            System.out.println(border + "├" + "─".repeat(BOX_WIDTH) + "┤" + RESET);
            System.out.println(border + "│" + RESET + "  " + statusColor + "[ " + BOLD + status + " ] " + RESET +
                GRAY + message + RESET +
                " ".repeat(Math.max(0, BOX_WIDTH - 2 - 7 - status.length() - message.length())) +
                border + "│" + RESET);
            System.out.println(border + "└" + "─".repeat(BOX_WIDTH) + "┘" + RESET);
        } else {
            System.out.println("├" + "─".repeat(BOX_WIDTH) + "┤");
            System.out.println("│  [ " + status + " ] " + message + " ".repeat(Math.max(0, BOX_WIDTH - 2 - 7 - status.length() - message.length())) + "│");
            System.out.println("└" + "─".repeat(BOX_WIDTH) + "┘");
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
