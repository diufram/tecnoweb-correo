package com.tecnoweb.correo.core.email;

public interface ProveedorDeCorreo {
    LectorDeCorreo lector();

    EnviadorDeCorreo enviador();
}
