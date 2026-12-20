package com.tecnoweb.correo.modules.interaccion;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Decide si un mensaje cierra la conversación: contiene una frase de cierre ("gracias", "ya funcionó"...) y no trae
 * una queja nueva ("gracias, pero sigue fallando"). Compara en minúsculas y sin tildes.
 */
final class PalabrasDeCierre {
    private static final List<String> FRASES_DE_CIERRE = List.of(
            "gracias", "es eso", "ya funciono", "listo", "ya quedo", "solucionado", "problema resuelto");
    private static final List<String> FRASES_DE_QUEJA = List.of(
            "pero", "sigue", "no funciona", "todavia", "aun no", "sin embargo", "tampoco", "aunque");

    private PalabrasDeCierre() {
    }

    static boolean indicaCierre(String mensaje) {
        String texto = normalizar(mensaje);
        return contieneAlguna(texto, FRASES_DE_CIERRE) && !contieneAlguna(texto, FRASES_DE_QUEJA);
    }

    static String normalizar(String mensaje) {
        String sinTildes = Normalizer.normalize(mensaje, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    private static boolean contieneAlguna(String texto, List<String> frases) {
        return frases.stream().anyMatch(frase -> Pattern
                .compile("(?<![a-z0-9])" + Pattern.quote(frase) + "(?![a-z0-9])").matcher(texto).find());
    }
}
