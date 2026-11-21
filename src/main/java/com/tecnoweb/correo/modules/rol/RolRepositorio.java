package com.tecnoweb.correo.modules.rol;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Rol;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class RolRepositorio {

    private final Supplier<EntityManager> fabricaGestores;

    public RolRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public RolRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public List<Rol> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT r FROM Rol r ORDER BY r.id", Rol.class).getResultList();
        } finally {
            gestor.close();
        }
    }

    public Optional<Rol> buscarPorNombre(String nombre) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT r FROM Rol r WHERE UPPER(r.nombre) = UPPER(:nombre)", Rol.class)
                    .setParameter("nombre", nombre)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }
}
