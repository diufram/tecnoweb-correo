package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.EjecutorTransaccion;
import com.tecnoweb.correo.core.models.Rol;
import java.util.List;
import java.util.Optional;

public class RolRepositorio {
    private final EjecutorTransaccion ejecutor;

    public RolRepositorio(EjecutorTransaccion ejecutor) {
        this.ejecutor = ejecutor;
    }

    public Rol crear(Rol rol) {
        return ejecutor.enTransaccion(gestor -> {
            gestor.persist(rol);
            return rol;
        });
    }

    public Optional<Rol> buscarPorNombre(String nombre) {
        return ejecutor.enTransaccion(gestor -> gestor
                .createQuery("SELECT r FROM Rol r WHERE UPPER(r.nombre) = UPPER(:nombre)", Rol.class)
                .setParameter("nombre", nombre)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public List<Rol> listar() {
        return ejecutor.enTransaccion(gestor -> gestor
                .createQuery("SELECT r FROM Rol r ORDER BY r.id", Rol.class)
                .getResultList());
    }
}
