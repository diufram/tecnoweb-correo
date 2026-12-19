package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.UsuarioCategoria;
import java.util.List;

public class UsuarioCategoriaRepositorio {
    private final Transacciones transacciones;

    public UsuarioCategoriaRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public UsuarioCategoria crear(UsuarioCategoria UsuarioCategoria) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(UsuarioCategoria);
            return UsuarioCategoria;
        });
    }

    public List<UsuarioCategoria> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM UsuarioCategoria e", UsuarioCategoria.class)
                .getResultList());
    }
}
