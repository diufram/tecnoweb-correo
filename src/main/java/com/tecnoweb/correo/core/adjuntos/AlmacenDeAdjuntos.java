package com.tecnoweb.correo.core.adjuntos;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** Guarda y lee los adjuntos de los tickets dentro de la carpeta {@code PATH_FILE}, con nombre UUID. */
public class AlmacenDeAdjuntos {
    public record Guardado(String nombreOriginal, String extension, String nombreAlmacenado, Path ruta) {
    }

    private static final Pattern EXTENSION_VALIDA = Pattern.compile("[a-z0-9]{1,10}");
    private static final Pattern NOMBRE_ALMACENADO_VALIDO = Pattern.compile("[A-Za-z0-9._-]+");
    private static final int NOMBRE_ORIGINAL_MAX = 255;
    private static final String EXTENSION_POR_DEFECTO = "bin";

    private final ConfiguracionAdjuntos configuracion;

    public AlmacenDeAdjuntos(ConfiguracionAdjuntos configuracion) {
        this.configuracion = configuracion;
    }

    public long maximoBytes() {
        return configuracion.maximoBytes();
    }

    public long maximoEnMb() {
        return configuracion.maximoEnMb();
    }

    /** Escribe el archivo en disco. Falla con un mensaje claro si {@code PATH_FILE} falta o no se puede escribir. */
    public Guardado guardar(AdjuntoRecibido adjunto) {
        Path carpeta = carpetaConfigurada();
        String nombreOriginal = limpiarNombre(adjunto.nombre());
        String extension = extensionDe(nombreOriginal);
        String nombreAlmacenado = UUID.randomUUID() + "." + extension;
        Path ruta = carpeta.resolve(nombreAlmacenado).toAbsolutePath().normalize();
        try {
            Files.createDirectories(carpeta);
            Files.write(ruta, adjunto.contenido());
        } catch (IOException ex) {
            throw new ErrorAplicacion("No se pudo guardar el adjunto '" + nombreOriginal
                    + "'. Revisa que la carpeta PATH_FILE exista y se pueda escribir.", ex);
        }
        return new Guardado(nombreOriginal, extension, nombreAlmacenado, ruta);
    }

    /** Borra archivos ya escritos, por ejemplo cuando la transacción del ticket falla. */
    public void eliminar(List<Guardado> guardados) {
        for (Guardado guardado : guardados) {
            try {
                Files.deleteIfExists(guardado.ruta());
            } catch (IOException ex) {
                // Un archivo huérfano no debe tapar el error original.
            }
        }
    }

    /** La ruta de un adjunto ya guardado; solo acepta archivos que estén dentro de {@code PATH_FILE}. */
    public Path resolver(String nombreAlmacenado) {
        Path carpeta = carpetaConfigurada().toAbsolutePath().normalize();
        if (!NOMBRE_ALMACENADO_VALIDO.matcher(nombreAlmacenado).matches()) {
            throw new ErrorNoEncontrado("El archivo del adjunto no está disponible.");
        }
        Path ruta = carpeta.resolve(nombreAlmacenado).normalize();
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw new ErrorNoEncontrado("El archivo del adjunto ya no está disponible en el servidor.");
        }
        return ruta;
    }

    /** El tamaño del archivo en disco, o vacío si no está configurado o ya no existe. */
    public java.util.Optional<Long> tamano(String nombreAlmacenado) {
        try {
            return java.util.Optional.of(Files.size(resolver(nombreAlmacenado)));
        } catch (ErrorAplicacion | IOException ex) {
            return java.util.Optional.empty();
        }
    }

    private Path carpetaConfigurada() {
        if (configuracion.carpeta() == null) {
            throw new ErrorAplicacion("El almacenamiento de adjuntos no está configurado: falta la variable PATH_FILE.");
        }
        return configuracion.carpeta();
    }

    private static String limpiarNombre(String nombre) {
        String soloNombre = nombre == null ? "" : nombre.replace('\\', '/');
        soloNombre = soloNombre.substring(soloNombre.lastIndexOf('/') + 1).trim();
        if (soloNombre.isEmpty()) {
            soloNombre = "adjunto";
        }
        return soloNombre.length() > NOMBRE_ORIGINAL_MAX ? soloNombre.substring(0, NOMBRE_ORIGINAL_MAX) : soloNombre;
    }

    private static String extensionDe(String nombre) {
        int punto = nombre.lastIndexOf('.');
        String extension = punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        return EXTENSION_VALIDA.matcher(extension).matches() ? extension : EXTENSION_POR_DEFECTO;
    }
}
