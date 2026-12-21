package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.Map;
import java.util.function.Function;

public class ProveedoresDeCorreo {
    private static final String VARIABLE_PROVEEDOR = "MAIL_PROVIDER";

    private final Map<String, FabricaDeProveedor> fabricas;

    public ProveedoresDeCorreo(Map<String, FabricaDeProveedor> fabricas) {
        this.fabricas = Map.copyOf(fabricas);
    }

    public ProveedorDeCorreo crearElConfigurado(Function<String, String> entorno, Logger logger) {
        String nombre = entorno.apply(VARIABLE_PROVEEDOR);
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("Falta definir " + VARIABLE_PROVEEDOR + ". Opciones: "
                    + fabricas.keySet());
        }
        return crear(nombre, entorno, logger);
    }

    public ProveedorDeCorreo crear(String nombre, Function<String, String> entorno, Logger logger) {
        FabricaDeProveedor fabrica = fabricas.get(nombre.trim().toLowerCase());
        if (fabrica == null) {
            throw new IllegalArgumentException("Proveedor de correo desconocido: '" + nombre + "'. Opciones: "
                    + fabricas.keySet());
        }
        return fabrica.crear(entorno, logger);
    }
}
