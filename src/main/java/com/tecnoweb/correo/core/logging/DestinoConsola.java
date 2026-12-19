package com.tecnoweb.correo.core.logging;

import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;

public class DestinoConsola implements DestinoLog {
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String RESET = "\u001B[0m";
    private static final String NEGRITA = "\u001B[1m";
    private static final String CIAN = "\u001B[96m";
    private static final String BLANCO = "\u001B[97m";
    private static final String GRIS = "\u001B[37m";
    private static final Map<NivelLog, String> COLORES = new EnumMap<>(Map.of(
            NivelLog.INFO, "\u001B[94m",
            NivelLog.EXITO, "\u001B[92m",
            NivelLog.ADVERTENCIA, "\u001B[93m",
            NivelLog.ERROR, "\u001B[91m"));

    private final PrintStream salida;
    private final boolean conColores;

    public DestinoConsola(PrintStream salida, boolean conColores) {
        this.salida = salida;
        this.conColores = conColores;
    }

    @Override
    public void escribir(NivelLog nivel, String origen, String mensaje, Throwable causa) {
        salida.println(conColores ? conColor(nivel, origen, mensaje) : sinColor(nivel, origen, mensaje));
        if (causa != null) {
            salida.println(trazaDe(causa));
        }
    }

    private String sinColor(NivelLog nivel, String origen, String mensaje) {
        return "[" + nivel.getEtiqueta() + "] " + origen + " - " + mensaje;
    }

    private String conColor(NivelLog nivel, String origen, String mensaje) {
        String color = COLORES.get(nivel);
        return "  " + color + "[ " + NEGRITA + nivel.getEtiqueta() + RESET + color + " ] " + RESET
                + BLANCO + LocalDateTime.now().format(FORMATO_HORA) + " " + RESET
                + CIAN + origen + " " + RESET
                + GRIS + mensaje + RESET;
    }

    private String trazaDe(Throwable causa) {
        StringWriter escritor = new StringWriter();
        causa.printStackTrace(new PrintWriter(escritor));
        return escritor.toString().stripTrailing();
    }
}
