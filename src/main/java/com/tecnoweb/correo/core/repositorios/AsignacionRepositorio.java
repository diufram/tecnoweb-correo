package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Asignacion;
import java.util.List;
import java.util.Optional;

public class AsignacionRepositorio {
    private final Transacciones transacciones;

    public AsignacionRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Asignacion crear(Asignacion Asignacion) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Asignacion);
            return Asignacion;
        });
    }

    public Asignacion actualizar(Asignacion Asignacion) {
        return transacciones.ejecutar(gestor -> gestor.merge(Asignacion));
    }

    public Optional<Asignacion> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Asignacion.class, id)));
    }

    public List<Asignacion> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Asignacion e ORDER BY e.id", Asignacion.class)
                .getResultList());
    }
}
