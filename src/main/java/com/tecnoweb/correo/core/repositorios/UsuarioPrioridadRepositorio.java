package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.UsuarioPrioridad;
import java.util.List;

public class UsuarioPrioridadRepositorio {
    private final Transacciones transacciones;

    public UsuarioPrioridadRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public UsuarioPrioridad crear(UsuarioPrioridad UsuarioPrioridad) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(UsuarioPrioridad);
            return UsuarioPrioridad;
        });
    }

    public List<UsuarioPrioridad> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM UsuarioPrioridad e", UsuarioPrioridad.class)
                .getResultList());
    }
}
