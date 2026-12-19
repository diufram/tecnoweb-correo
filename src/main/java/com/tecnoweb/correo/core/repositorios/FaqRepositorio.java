package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Faq;
import java.util.List;
import java.util.Optional;

public class FaqRepositorio {
    private final Transacciones transacciones;

    public FaqRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Faq crear(Faq Faq) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Faq);
            return Faq;
        });
    }

    public Faq actualizar(Faq Faq) {
        return transacciones.ejecutar(gestor -> gestor.merge(Faq));
    }

    public Optional<Faq> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Faq.class, id)));
    }

    public List<Faq> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Faq e ORDER BY e.id", Faq.class)
                .getResultList());
    }
}
