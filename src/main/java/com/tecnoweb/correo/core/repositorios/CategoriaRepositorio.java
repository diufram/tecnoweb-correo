package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Categoria;
import java.util.List;
import java.util.Optional;

public class CategoriaRepositorio {
    private final Transacciones transacciones;

    public CategoriaRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Categoria crear(Categoria Categoria) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Categoria);
            return Categoria;
        });
    }

    public Categoria actualizar(Categoria Categoria) {
        return transacciones.ejecutar(gestor -> gestor.merge(Categoria));
    }

    public Optional<Categoria> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Categoria.class, id)));
    }

    public List<Categoria> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Categoria e ORDER BY e.id", Categoria.class)
                .getResultList());
    }

    public Optional<Categoria> buscarPorNombre(String nombre) {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Categoria e WHERE UPPER(e.nombre) = UPPER(:nombre)", Categoria.class)
                .setParameter("nombre", nombre)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }
}
