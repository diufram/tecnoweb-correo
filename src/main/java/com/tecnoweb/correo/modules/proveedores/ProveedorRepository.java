package com.tecnoweb.correo.modules.proveedores;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import jakarta.persistence.EntityManager;
import java.util.List;

public class ProveedorRepository {

    public List<Proveedor> listarProveedores() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Proveedor p", Proveedor.class).getResultList();
        } finally {
            em.close();
        }
    }
}
