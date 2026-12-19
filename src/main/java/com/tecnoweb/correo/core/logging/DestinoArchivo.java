package com.tecnoweb.correo.core.logging;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

public class DestinoArchivo implements DestinoLog {
    public static final long TAMANIO_MAXIMO_POR_DEFECTO = 5L * 1024 * 1024;

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final String SUFIJO_RESPALDO = ".1";

    private final Path archivo;
    private final long tamanioMaximo;
    private final Predicate<NivelLog> aceptaNivel;
    private boolean falloReportado;

    public DestinoArchivo(Path archivo, Predicate<NivelLog> aceptaNivel) {
        this(archivo, aceptaNivel, TAMANIO_MAXIMO_POR_DEFECTO);
    }

    public DestinoArchivo(Path archivo, Predicate<NivelLog> aceptaNivel, long tamanioMaximo) {
        this.archivo = archivo;
        this.aceptaNivel = aceptaNivel;
        this.tamanioMaximo = tamanioMaximo;
    }

    @Override
    public synchronized void escribir(NivelLog nivel, String origen, String mensaje, Throwable causa) {
        if (!aceptaNivel.test(nivel)) {
            return;
        }
        try {
            Files.createDirectories(archivo.toAbsolutePath().getParent());
            rotarSiHaceFalta();
            Files.writeString(archivo, armarEntrada(nivel, origen, mensaje, causa) + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            reportarFalloUnaVez(ex);
        }
    }

    private String armarEntrada(NivelLog nivel, String origen, String mensaje, Throwable causa) {
        StringBuilder entrada = new StringBuilder()
                .append(LocalDateTime.now().format(FORMATO_FECHA))
                .append(" [").append(nivel.getEtiqueta()).append("] ")
                .append(origen).append(" - ")
                .append(enUnaLinea(mensaje));
        if (causa != null) {
            entrada.append(System.lineSeparator()).append(trazaDe(causa));
        }
        return entrada.toString();
    }

    private String enUnaLinea(String texto) {
        return texto == null ? "" : texto.replaceAll("[\\r\\n]+", " ");
    }

    private String trazaDe(Throwable causa) {
        StringWriter escritor = new StringWriter();
        causa.printStackTrace(new PrintWriter(escritor));
        return escritor.toString().stripTrailing();
    }

    private void rotarSiHaceFalta() throws IOException {
        if (Files.exists(archivo) && Files.size(archivo) >= tamanioMaximo) {
            Files.move(archivo, archivo.resolveSibling(archivo.getFileName() + SUFIJO_RESPALDO),
                    StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void reportarFalloUnaVez(IOException ex) {
        if (!falloReportado) {
            falloReportado = true;
            System.err.println("No se pudo escribir el archivo de log " + archivo + ": " + ex.getMessage());
        }
    }
}
