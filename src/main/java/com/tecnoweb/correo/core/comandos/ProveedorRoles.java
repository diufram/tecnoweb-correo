package com.tecnoweb.correo.core.comandos;

import java.util.Optional;

/** Permite al núcleo conocer el rol de un remitente sin depender del módulo de usuarios. */
public interface ProveedorRoles {

    /** @return el rol del usuario si existe y está activo; vacío en cualquier otro caso */
    Optional<String> rolActivoDe(String correo);
}
