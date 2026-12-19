package com.tecnoweb.correo.core.errores;

import java.util.Optional;

public record ResultadoManejo(Optional<String> mensajeParaUsuario, boolean reintentar) {
    public static ResultadoManejo responder(String mensaje) {
        return new ResultadoManejo(Optional.of(mensaje), false);
    }

    public static ResultadoManejo reintentarEnSilencio() {
        return new ResultadoManejo(Optional.empty(), true);
    }
}
