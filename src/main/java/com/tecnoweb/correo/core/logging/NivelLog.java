package com.tecnoweb.correo.core.logging;

public enum NivelLog {
    INFO("INFO"),
    EXITO("SUCCESS"),
    ADVERTENCIA("WARNING"),
    ERROR("ERROR");

    private final String etiqueta;

    NivelLog(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
