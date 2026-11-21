package com.tecnoweb.correo.core.logging;

import io.github.cdimascio.dotenv.Dotenv;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;

public final class ConfiguradorLogs {

    private static final String DEFAULT_LOG_DIR = "logs";

    private ConfiguradorLogs() {
    }

    public static void configurar() {
        try {
            InputStream is = ConfiguradorLogs.class.getClassLoader().getResourceAsStream("logging.properties");
            if (is != null) {
                LogManager.getLogManager().readConfiguration(is);
            }
        } catch (Exception e) {
            // Ignore, will use default
        }

        Dotenv dotenv = Dotenv.load();
        String rootLevelValue = dotenv.get("APP_LOG_LEVEL", "INFO");
        boolean useColors = leerBooleano(dotenv.get("APP_LOG_COLORS", "true"));

        Level rootLevel = leerNivel(rootLevelValue, Level.INFO);
        Logger root = Logger.getLogger("");
        root.setLevel(rootLevel);

        Bitacora.configurarLogEnArchivo(Path.of(dotenv.get("APP_LOG_DIR", DEFAULT_LOG_DIR)));
    }

    private static boolean leerBooleano(String value) {
        return value != null && ("true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value));
    }

    private static Level leerNivel(String value, Level fallback) {
        try {
            return Level.parse(value.toUpperCase());
        } catch (Exception e) {
            return fallback;
        }
    }
}
