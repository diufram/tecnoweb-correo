package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.dto.ValorParametro;
import java.util.Map;

/**
 * Valores de un comando ya validados. Solo contiene los campos declarados en el esquema
 * del comando; los accesores devuelven {@code null} cuando el campo no se envió.
 */
public final class Parametros {

    private final Map<String, ValorParametro> valores;

    private Parametros(Map<String, ValorParametro> valores) {
        this.valores = Map.copyOf(valores);
    }

    public static Parametros de(Map<String, ValorParametro> valores) {
        return new Parametros(valores);
    }

    public boolean tiene(String nombre) {
        return valores.containsKey(nombre);
    }

    public int cantidad() {
        return valores.size();
    }

    public String texto(String nombre) {
        ValorParametro valor = valores.get(nombre);
        return valor == null ? null : valor.getValorCrudo();
    }

    public Long entero(String nombre) {
        String texto = texto(nombre);
        return texto == null ? null : Long.valueOf(texto);
    }

    public Boolean booleano(String nombre) {
        String texto = texto(nombre);
        return texto == null ? null : Boolean.valueOf(texto);
    }
}
