package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Prioridad;
import java.util.List;
import java.util.Optional;

public class PrioridadRepositorio {
    private final Transacciones transacciones;

    public PrioridadRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Prioridad crear(Prioridad Prioridad) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Prioridad);
            return Prioridad;
        });
    }

    public Prioridad actualizar(Prioridad Prioridad) {
        return transacciones.ejecutar(gestor -> gestor.merge(Prioridad));
    }

    public Optional<Prioridad> buscarPorCodigo(String codigo) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Prioridad.class, codigo)));
    }

    public List<Prioridad> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Prioridad e ORDER BY e.codigo", Prioridad.class)
                .getResultList());
    }
}
