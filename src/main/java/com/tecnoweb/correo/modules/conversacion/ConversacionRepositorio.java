package com.tecnoweb.correo.modules.conversacion;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Mensaje;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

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
            return gestor.createQuery("SELECT c FROM Conversacion c LEFT JOIN FETCH c.faq WHERE c.id = :id",
                            Conversacion.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public List<Conversacion> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT c FROM Conversacion c LEFT JOIN FETCH c.faq ORDER BY c.id",
                            Conversacion.class)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Map<Long, LocalDateTime> listarPrimerasRespuestas() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT m.conversacion.id, MIN(m.fechaCreacion) FROM Mensaje m "
                                    + "WHERE m.emisor = 'tecnico' GROUP BY m.conversacion.id",
                            Object[].class)
                    .getResultStream()
                    .collect(Collectors.toMap(fila -> (Long) fila[0], fila -> (LocalDateTime) fila[1]));
        } finally {
            gestor.close();
        }
    }

    public List<Mensaje> listarMensajes(long conversacionId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT m FROM Mensaje m WHERE m.conversacion.id = :conversacionId ORDER BY m.id",
                            Mensaje.class)
                    .setParameter("conversacionId", conversacionId)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }
}
