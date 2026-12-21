package com.tecnoweb.correo.core.email;

public record ResultadoEnvio(Estado estado, String mensajeError) {
    public enum Estado {
        EXITO,
        ERROR_TRANSITORIO,
        ERROR_PERMANENTE
    }

    public static ResultadoEnvio exito() {
        return new ResultadoEnvio(Estado.EXITO, null);
    }

    public static ResultadoEnvio errorTransitorio(String mensajeError) {
        return new ResultadoEnvio(Estado.ERROR_TRANSITORIO, mensajeError);
    }

    public static ResultadoEnvio errorPermanente(String mensajeError) {
        return new ResultadoEnvio(Estado.ERROR_PERMANENTE, mensajeError);
    }

    public boolean esExitoso() {
        return estado == Estado.EXITO;
    }

    public boolean esErrorPermanente() {
        return estado == Estado.ERROR_PERMANENTE;
    }
}
