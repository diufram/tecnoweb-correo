package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.InteraccionMensaje;
import java.util.List;
import java.util.Optional;

public class InteraccionMensajeRepositorio {
    private final Transacciones transacciones;

    public InteraccionMensajeRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public InteraccionMensaje crear(InteraccionMensaje InteraccionMensaje) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(InteraccionMensaje);
            return InteraccionMensaje;
        });
    }

    public InteraccionMensaje actualizar(InteraccionMensaje InteraccionMensaje) {
        return transacciones.ejecutar(gestor -> gestor.merge(InteraccionMensaje));
    }

    public Optional<InteraccionMensaje> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(InteraccionMensaje.class, id)));
    }

    public List<InteraccionMensaje> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM InteraccionMensaje e ORDER BY e.id", InteraccionMensaje.class)
                .getResultList());
    }
}
