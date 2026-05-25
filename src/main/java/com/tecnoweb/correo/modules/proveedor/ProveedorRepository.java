package com.tecnoweb.correo.modules.proveedor;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import jakarta.persistence.EntityManager;

import java.util.List;

public class ProveedorRepository {
    public List<Proveedor> findAll() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Proveedor p", Proveedor.class).getResultList();
        } finally {
            em.close();
        }
    }


    public Proveedor findById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Proveedor.class, id);
        } finally {
            em.close();
        }
    }

}
