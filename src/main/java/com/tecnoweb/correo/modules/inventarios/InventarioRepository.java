package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import jakarta.persistence.EntityManager;
import java.util.List;

public class InventarioRepository {

    public Propietario findPropietarioByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Propietario> propietarios = em.createQuery(
                    "SELECT p FROM Propietario p WHERE LOWER(p.email) = LOWER(:email)",
                    Propietario.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return propietarios.isEmpty() ? null : propietarios.get(0);
        } finally {
            em.close();
        }
    }

    public List<Compra> buscarPorEstados(List<String> estados) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT c FROM Compra c "
                            + "JOIN FETCH c.proveedor "
                            + "LEFT JOIN FETCH c.propietarioCompra "
                            + "LEFT JOIN FETCH c.detalles d "
                            + "LEFT JOIN FETCH d.producto "
                            + "WHERE c.estado IN (:estados)",
                    Compra.class
            ).setParameter("estados", estados).getResultList();
        } finally {
            em.close();
        }
    }
}
