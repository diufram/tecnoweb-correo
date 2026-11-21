package com.tecnoweb.correo.modules.rol;

import com.tecnoweb.correo.core.database.models.Rol;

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

    public Rol comoRol() {
        Rol rol = new Rol();
        rol.setId(id);
        rol.setNombre(name());
        return rol;
    }
}
