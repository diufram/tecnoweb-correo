package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.InteraccionBot;
import java.util.List;
import java.util.Optional;

public class InteraccionBotRepositorio {
    private final Transacciones transacciones;

    public InteraccionBotRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public InteraccionBot crear(InteraccionBot InteraccionBot) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(InteraccionBot);
            return InteraccionBot;
        });
    }

    public InteraccionBot actualizar(InteraccionBot InteraccionBot) {
        return transacciones.ejecutar(gestor -> gestor.merge(InteraccionBot));
    }

    public Optional<InteraccionBot> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(InteraccionBot.class, id)));
    }

    public List<InteraccionBot> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM InteraccionBot e ORDER BY e.id", InteraccionBot.class)
                .getResultList());
    }
}
