package com.tecnoweb.correo.core.database;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.util.function.Function;
import java.util.function.Supplier;
import org.hibernate.HibernateException;

public class Transacciones {
    private final ConexionDatabase conexion;
    private final ThreadLocal<EntityManager> gestorActual = new ThreadLocal<>();

    public Transacciones(ConexionDatabase conexion) {
        this.conexion = conexion;
    }

    public <T> T ejecutar(Function<EntityManager, T> accion) {
        EntityManager existente = gestorActual.get();
        return existente != null ? accion.apply(existente) : ejecutarEnTransaccionNueva(accion);
    }

    public <T> T ejecutar(Supplier<T> accion) {
        return ejecutar(gestor -> accion.get());
    }

    private <T> T ejecutarEnTransaccionNueva(Function<EntityManager, T> accion) {
        EntityManager gestor = conexion.crearGestor();
        gestorActual.set(gestor);
        try {
            gestor.getTransaction().begin();
            T resultado = accion.apply(gestor);
            gestor.getTransaction().commit();
            return resultado;
        } catch (RuntimeException ex) {
            revertir(gestor);
            throw traducir(ex);
        } finally {
            gestorActual.remove();
            gestor.close();
        }
    }

    private void revertir(EntityManager gestor) {
        try {
            if (gestor.getTransaction().isActive()) {
                gestor.getTransaction().rollback();
            }
        } catch (RuntimeException ignorado) {
            gestor.clear();
        }
    }

    private RuntimeException traducir(RuntimeException error) {
        boolean esFalloDePersistencia = error instanceof PersistenceException || error instanceof HibernateException;
        return esFalloDePersistencia ? ErrorBaseDatos.desde(error) : error;
    }
}
