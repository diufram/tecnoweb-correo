package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.UsuarioAsignacion;
import java.util.List;

public class UsuarioAsignacionRepositorio {
    private final Transacciones transacciones;

    public UsuarioAsignacionRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public UsuarioAsignacion crear(UsuarioAsignacion UsuarioAsignacion) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(UsuarioAsignacion);
            return UsuarioAsignacion;
        });
    }

    public List<UsuarioAsignacion> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM UsuarioAsignacion e", UsuarioAsignacion.class)
                .getResultList());
    }
}
