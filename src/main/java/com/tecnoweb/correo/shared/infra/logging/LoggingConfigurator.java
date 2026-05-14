package com.tecnoweb.correo.shared.infra.logging;

import io.github.cdimascio.dotenv.Dotenv;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Locale;
import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggingConfigurator {

    private LoggingConfigurator() {
    }

    public static void configure() {
        Dotenv dotenv = Dotenv.load();
        String format = dotenv.get("APP_LOG_FORMAT", "maven").toLowerCase(Locale.ROOT);
        String rootLevelValue = dotenv.get("APP_LOG_LEVEL", "INFO");
        boolean useColors = parseBoolean(dotenv.get("APP_LOG_COLORS", "true"));
        Level rootLevel = parseLevel(rootLevelValue, Level.INFO);

        Logger root = Logger.getLogger("");
        root.setLevel(rootLevel);

        Formatter formatter = "jul".equals(format) ? new java.util.logging.SimpleFormatter() : new MavenLikeFormatter(useColors);

        for (Handler handler : root.getHandlers()) {
            if (handler instanceof ConsoleHandler) {
                handler.setLevel(rootLevel);
                handler.setFormatter(formatter);
            }
        }
    }

    private static boolean parseBoolean(String value) {
        return value != null && ("true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value));
    }

    private static Level parseLevel(String value, Level fallback) {
        try {
            return Level.parse(value.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return fallback;
        }
    }

    private static final class MavenLikeFormatter extends Formatter {
        private static final String RESET = "\u001B[0m";
        private static final String BLUE = "\u001B[34m";
        private static final String YELLOW = "\u001B[33m";
        private static final String RED = "\u001B[31m";
        private static final String GRAY = "\u001B[90m";

        private final boolean useColors;

        private MavenLikeFormatter(boolean useColors) {
            this.useColors = useColors;
        }

        @Override
        public String format(LogRecord record) {
            String level = mapLevel(record.getLevel());
            String message = formatMessage(record);
            StringBuilder sb = new StringBuilder();
            sb.append('[').append(colorize(level)).append("] ").append(message).append(System.lineSeparator());
            if (record.getThrown() != null) {
                StringWriter sw = new StringWriter();
                PrintWriter pw = new PrintWriter(sw);
                record.getThrown().printStackTrace(pw);
                sb.append(sw);
            }
            return sb.toString();
        }

        private String mapLevel(Level level) {
            if (level.intValue() >= Level.SEVERE.intValue()) {
                return "ERROR";
            }
            if (level.intValue() >= Level.WARNING.intValue()) {
                return "WARN";
            }
            if (level.intValue() >= Level.INFO.intValue()) {
                return "INFO";
            }
            return "DEBUG";
        }

        private String colorize(String level) {
            if (!useColors) {
                return level;
            }
            return switch (level) {
                case "INFO" -> BLUE + level + RESET;
                case "WARN" -> YELLOW + level + RESET;
                case "ERROR" -> RED + level + RESET;
                default -> GRAY + level + RESET;
            };
        }
    }
}
