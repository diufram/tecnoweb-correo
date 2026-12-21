package com.tecnoweb.correo.modules.interaccion;

import java.util.List;

/** Fuente de la que el bot saca la información con la que responde. */
public interface BaseDeConocimiento {
    /** Las entradas relevantes para la consulta, de la más a la menos relevante; vacío si ninguna lo es. */
    List<EntradaDeConocimiento> buscar(String consulta, int maximo);
}
