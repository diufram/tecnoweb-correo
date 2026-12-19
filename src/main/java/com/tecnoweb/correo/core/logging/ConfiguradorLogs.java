package com.tecnoweb.correo.core.logging;

import io.github.cdimascio.dotenv.Dotenv;
import java.nio.file.Path;
import java.util.List;

public final class ConfiguradorLogs {
    private static final String DIRECTORIO_POR_DEFECTO = "logs";
    private static final String ARCHIVO_ACCESO = "access.log";
    private static final String ARCHIVO_ERRORES = "error.log";

    private ConfiguradorLogs() {
    }

    public static Logger crearLogger(String origen) {
        Dotenv entorno = Dotenv.configure().ignoreIfMissing().load();
        boolean conColores = Boolean.parseBoolean(entorno.get("APP_LOG_COLORS", "true"));
        Path directorio = Path.of(entorno.get("APP_LOG_DIR", DIRECTORIO_POR_DEFECTO));
        return new Logger(origen, List.of(
                new DestinoConsola(System.out, conColores),
                new DestinoArchivo(directorio.resolve(ARCHIVO_ACCESO), nivel -> nivel != NivelLog.ERROR),
                new DestinoArchivo(directorio.resolve(ARCHIVO_ERRORES), nivel -> nivel == NivelLog.ERROR)));
    }
}
