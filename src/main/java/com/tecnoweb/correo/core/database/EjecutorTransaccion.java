package com.tecnoweb.correo.core.database;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.util.function.Function;
import java.util.function.Supplier;
import org.hibernate.HibernateException;

public class EjecutorTransaccion {
    private final ConexionBd conexion;
    private final ClasificadorErrorBd clasificador = new ClasificadorErrorBd();
    private final ThreadLocal<EntityManager> gestorActual = new ThreadLocal<>();

    public EjecutorTransaccion(ConexionBd conexion) {
        this.conexion = conexion;
    }

    public <T> T enTransaccion(Function<EntityManager, T> accion) {
        EntityManager existente = gestorActual.get();
        if (existente != null) {
            return accion.apply(existente);
        }
        return ejecutarEnTransaccionNueva(accion);
    }

    public <T> T enTransaccion(Supplier<T> accion) {
        return enTransaccion(gestor -> accion.get());
    }

    public void ejecutar(Runnable accion) {
        enTransaccion(gestor -> {
            accion.run();
            return null;
        });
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
        if (error instanceof PersistenceException || error instanceof HibernateException) {
            return new ErrorBaseDatos(error, clasificador.clasificar(error));
        }
        return error;
    }
}
