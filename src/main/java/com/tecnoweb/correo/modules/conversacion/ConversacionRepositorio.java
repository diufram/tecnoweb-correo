package com.tecnoweb.correo.modules.conversacion;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Conversacion;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.function.Supplier;

public class ConversacionRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public ConversacionRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public ConversacionRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public Optional<Conversacion> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return Optional.ofNullable(gestor.find(Conversacion.class, id));
        } finally {
            gestor.close();
        }
    }
}
