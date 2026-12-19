package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Usuario;
import java.util.List;
import java.util.Optional;

public class UsuarioRepositorio {
    private final Transacciones transacciones;

    public UsuarioRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Usuario crear(Usuario usuario) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(usuario);
            return usuario;
        });
    }

    public Usuario actualizar(Usuario usuario) {
        return transacciones.ejecutar(gestor -> gestor.merge(usuario));
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.id = :id", Usuario.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst());
    }

    public Optional<Usuario> buscarPorCorreo(String correo) {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE LOWER(u.correo) = LOWER(:correo)",
                        Usuario.class)
                .setParameter("correo", correo)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public boolean existePorCorreo(String correo) {
        return buscarPorCorreo(correo).isPresent();
    }

    public List<Usuario> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol ORDER BY u.id", Usuario.class)
                .getResultList());
    }
}
