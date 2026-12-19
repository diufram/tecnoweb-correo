package com.tecnoweb.correo.core.comandos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record ComandoLeido(String nombre, List<Object> valores) {
    public ComandoLeido {
        valores = Collections.unmodifiableList(new ArrayList<>(valores));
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
