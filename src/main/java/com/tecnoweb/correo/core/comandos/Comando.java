package com.tecnoweb.correo.core.comandos;

import java.util.List;

public record Comando(String nombre, List<Object> valores) {
    public Comando {
        valores = valores.stream().toList();
    }

    public static Comando desde(String asunto) {
        return AnalizadorLexico.leer(asunto);
    }

    public static boolean tieneFormato(String asunto) {
        try {
            desde(asunto);
            return true;
        } catch (ErrorComando ex) {
            return false;
        }
    }

    @Override
    public List<Object> valores() {
        return valores;
    }

    public Object valor(int posicion) {
        return posicion < valores.size() ? valores.get(posicion) : null;
    }

    public void verificarCantidad(int maximo) {
        if (valores.size() > maximo) {
            throw new ErrorComando("Se esperaban como máximo " + maximo + " valores y llegaron "
                    + valores.size() + ".");
        }
    }
}
