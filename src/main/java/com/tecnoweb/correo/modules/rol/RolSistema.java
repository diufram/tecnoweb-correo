package com.tecnoweb.correo.modules.rol;

import com.tecnoweb.correo.core.database.models.Rol;

/**
 * Roles del sistema con su id fijo. Las semillas los crean en este orden, por eso los registros
 * guardan la llave foránea por id y no hace falta consultar la tabla {@code rol}.
 */
public enum RolSistema {

    DIRECTOR(1L),
    TECNICO(2L),
    DOCENTE(3L),
    ESTUDIANTE(4L);

    private final long id;

    RolSistema(long id) {
        this.id = id;
    }

    public long getId() {
        return id;
    }

    /** Referencia al rol por su id, con el nombre ya cargado, lista para asignarla a un usuario nuevo. */
    public Rol comoRol() {
        Rol rol = new Rol();
        rol.setId(id);
        rol.setNombre(name());
        return rol;
    }
}
