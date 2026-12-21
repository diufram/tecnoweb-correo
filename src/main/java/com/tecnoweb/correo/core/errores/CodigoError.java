package com.tecnoweb.correo.core.errores;

/** Códigos de error que se informan al usuario (docs/arquitectura/02-funcionamiento-general-correo.md, 4.2). */
public enum CodigoError {
    E01("Sintaxis inválida del asunto"),
    E02("Comando desconocido o correo no reconocido"),
    E03("Falta un parámetro obligatorio"),
    E04("Tipo de dato incorrecto"),
    E05("Parámetro no definido para ese comando"),
    E06("Remitente no registrado, inactivo o no autorizado"),
    E07("Registro no encontrado"),
    E08("Regla de negocio incumplida");

    private final String significado;

    CodigoError(String significado) {
        this.significado = significado;
    }

    public String getSignificado() {
        return significado;
    }
}
