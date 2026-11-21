package com.tecnoweb.correo.core.validacion;

/** Campo de un comando: su nombre, el tipo esperado y si es obligatorio. */
public record Campo(String nombre, TipoCampo tipo, boolean obligatorio) {

    public Campo comoObligatorio() {
        return new Campo(nombre, tipo, true);
    }
}
