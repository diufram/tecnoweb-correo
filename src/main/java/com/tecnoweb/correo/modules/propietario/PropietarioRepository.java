package com.tecnoweb.correo.modules.propietario;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import jakarta.persistence.EntityManager;

public class PropietarioRepository {

    public Propietario getAsPropietario(Long userId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Propietario.class, userId);
        } finally {
            em.close();
        }
    }
}
