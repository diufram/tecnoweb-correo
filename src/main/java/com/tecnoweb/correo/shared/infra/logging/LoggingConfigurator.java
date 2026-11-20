package com.tecnoweb.correo.shared.infra.logging;

import io.github.cdimascio.dotenv.Dotenv;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;

public final class LoggingConfigurator {

    private static final String DEFAULT_LOG_DIR = "logs";

    private LoggingConfigurator() {
    }

    public static void configure() {
        try {
            InputStream is = LoggingConfigurator.class.getClassLoader().getResourceAsStream("logging.properties");
            if (is != null) {
                LogManager.getLogManager().readConfiguration(is);
            }
        } catch (Exception e) {
            // Ignore, will use default
        }

        Dotenv dotenv = Dotenv.load();
        String rootLevelValue = dotenv.get("APP_LOG_LEVEL", "INFO");
        boolean useColors = parseBoolean(dotenv.get("APP_LOG_COLORS", "true"));

        Level rootLevel = parseLevel(rootLevelValue, Level.INFO);
        Logger root = Logger.getLogger("");
        root.setLevel(rootLevel);

        AppLogger.configureFileLogging(Path.of(dotenv.get("APP_LOG_DIR", DEFAULT_LOG_DIR)));
    }

    private static boolean parseBoolean(String value) {
        return value != null && ("true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value));
    }

    private static Level parseLevel(String value, Level fallback) {
        try {
            return Level.parse(value.toUpperCase());
        } catch (Exception e) {
            return fallback;
        }
    }
}
