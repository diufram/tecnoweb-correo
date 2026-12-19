package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Rol;
import java.util.List;
import java.util.Optional;

public class RolRepositorio {
    private final Transacciones transacciones;

    public RolRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Rol crear(Rol rol) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(rol);
            return rol;
        });
    }

    public Optional<Rol> buscarPorCodigo(String codigo) {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT r FROM Rol r WHERE UPPER(r.codigo) = UPPER(:codigo)", Rol.class)
                .setParameter("codigo", codigo)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Optional<Rol> buscarPorNombre(String nombre) {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT r FROM Rol r WHERE UPPER(r.nombre) = UPPER(:nombre)", Rol.class)
                .setParameter("nombre", nombre)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public List<Rol> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT r FROM Rol r ORDER BY r.codigo", Rol.class)
                .getResultList());
    }
}
