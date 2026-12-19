package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.function.Function;

@FunctionalInterface
public interface FabricaDeProveedor {
    ProveedorDeCorreo crear(Function<String, String> entorno, Logger logger);
}
