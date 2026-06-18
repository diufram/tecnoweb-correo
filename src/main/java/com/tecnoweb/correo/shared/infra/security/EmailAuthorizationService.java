package com.tecnoweb.correo.shared.infra.security;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import jakarta.persistence.EntityManager;

public class EmailAuthorizationService {

    public boolean isRegisteredSender(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class
            ).setParameter("email", normalizedEmail).getSingleResult();
            return count > 0;
        } finally {
            em.close();
        }
    }

    public String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }

        String value = email.trim();
        int start = value.indexOf('<');
        int end = value.indexOf('>');
        if (start >= 0 && end > start) {
            value = value.substring(start + 1, end).trim();
        }
        return value.toLowerCase();
    }
}
