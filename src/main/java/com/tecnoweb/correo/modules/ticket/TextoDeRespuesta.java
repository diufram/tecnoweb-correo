package com.tecnoweb.correo.modules.ticket;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Deja solo lo que el solicitante escribió en una respuesta, sin el historial que su cliente de correo cita. */
final class TextoDeRespuesta {
    private static final Pattern INICIO_DE_CITA = Pattern.compile("(?i)^(el|on)\\s.+");
    private static final Pattern FIN_DE_CITA = Pattern.compile("(?i).*(escribi[óo]|wrote):\\s*$");
    private static final Pattern MENSAJE_ORIGINAL = Pattern.compile(
            "(?i)^\\s*-{2,}\\s*(original message|mensaje original|forwarded message).*");
    private static final int LINEAS_QUE_PUEDE_OCUPAR_LA_CABECERA = 3;

    private TextoDeRespuesta() {
    }

    /** Corta desde "El … escribió:" (o "On … wrote:", o un "Mensaje original") y quita las líneas que empiezan con {@code >}. */
    static String sinCitas(String cuerpo) {
        if (cuerpo == null) {
            return "";
        }
        List<String> lineas = List.of(cuerpo.replace("\r\n", "\n").split("\n", -1));
        List<String> propias = new ArrayList<>();
        for (int i = 0; i < lineas.size(); i++) {
            String linea = lineas.get(i);
            if (MENSAJE_ORIGINAL.matcher(linea).matches() || empiezaUnaCita(lineas, i)) {
                break;
            }
            if (!linea.stripLeading().startsWith(">")) {
                propias.add(linea);
            }
        }
        return String.join("\n", propias).trim();
    }

    /** La cabecera de la cita ("El lun, 21 dic … escribió:") puede ocupar varias líneas si el cliente la parte. */
    private static boolean empiezaUnaCita(List<String> lineas, int desde) {
        if (!INICIO_DE_CITA.matcher(lineas.get(desde).trim()).matches()) {
            return false;
        }
        StringBuilder junto = new StringBuilder();
        for (int i = desde; i < Math.min(lineas.size(), desde + LINEAS_QUE_PUEDE_OCUPAR_LA_CABECERA); i++) {
            junto.append(lineas.get(i).trim()).append(' ');
            if (FIN_DE_CITA.matcher(junto.toString().trim()).matches()) {
                return true;
            }
        }
        return false;
    }
}
