package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.comandos.Respuesta;

/**
 * Reconoce los correos que son la respuesta a un hilo que el sistema inició (por ejemplo, el de un ticket) y los
 * guarda donde corresponde. El procesador los consulta antes de leer el asunto como comando, así una respuesta nunca
 * se confunde con un comando mal escrito.
 */
public interface ManejadorDeRespuestaDeHilo {
    /**
     * {@code corresponde} indica si el correo pertenece a un hilo y ya se guardó. {@code respuesta} es el correo que
     * hay que devolver al remitente, o nulo si no hay nada que contestar.
     */
    record Resultado(boolean corresponde, Respuesta respuesta) {
        public static final Resultado NO_CORRESPONDE = new Resultado(false, null);

        public static Resultado guardado() {
            return new Resultado(true, null);
        }

        public static Resultado guardadoConRespuesta(Respuesta respuesta) {
            return new Resultado(true, respuesta);
        }
    }

    Resultado intentar(CorreoRecibido correo);
}
