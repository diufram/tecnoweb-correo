package com.tecnoweb.correo.core.errores;

import java.util.Optional;

public record ResultadoManejo(Optional<String> mensajeParaUsuario, boolean reintentar, Optional<CodigoError> codigo) {
    public ResultadoManejo(Optional<String> mensajeParaUsuario, boolean reintentar) {
        this(mensajeParaUsuario, reintentar, Optional.empty());
    }

    public static ResultadoManejo responder(String mensaje) {
        return new ResultadoManejo(Optional.of(mensaje), false);
    }

    public static ResultadoManejo responder(String mensaje, CodigoError codigo) {
        return new ResultadoManejo(Optional.of(mensaje), false, Optional.of(codigo));
    }

    public static ResultadoManejo reintentarEnSilencio() {
        return new ResultadoManejo(Optional.empty(), true);
    }
}
