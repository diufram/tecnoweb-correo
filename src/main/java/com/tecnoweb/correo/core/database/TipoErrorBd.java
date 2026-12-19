package com.tecnoweb.correo.core.database;

public enum TipoErrorBd {
    CONEXION(null, true),
    CONCURRENCIA(null, true),
    TIEMPO_AGOTADO(null, true),
    DATO_DUPLICADO("Ya existe un registro con esos datos.", false),
    REFERENCIA_INVALIDA("La operación afecta a datos relacionados o hace referencia a datos que no existen.", false),
    DATO_OBLIGATORIO("Falta un dato obligatorio.", false),
    DATO_DEMASIADO_LARGO("Uno de los datos supera el largo permitido.", false),
    DATO_INVALIDO("Uno de los datos no tiene un valor válido.", false),
    DESCONOCIDO("Ocurrió un error, inténtalo nuevamente.", false);

    private final String mensajeParaUsuario;
    private final boolean recuperable;

    TipoErrorBd(String mensajeParaUsuario, boolean recuperable) {
        this.mensajeParaUsuario = mensajeParaUsuario;
        this.recuperable = recuperable;
    }

    public String getMensajeParaUsuario() {
        return mensajeParaUsuario;
    }

    public boolean esRecuperable() {
        return recuperable;
    }
}
