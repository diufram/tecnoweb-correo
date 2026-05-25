/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.seeders.DataSeeder;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.Pop3EmailClient;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import jakarta.persistence.EntityManager;
import java.util.logging.Logger;

public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        LoggingConfigurator.configure();

        DataSeeder.seedIfEmpty();

        EntityManager em = null;
        try {
            em = HibernateUtil.getEntityManager();
            LOGGER.info("Conexion a la base de datos verificada.");
        } finally {
            if (em != null && em.isOpen()) {
                em.close();
            }
        }

        MailCredentials credentials = new MailCredentials();
        Pop3EmailClient pop3EmailClient = new Pop3EmailClient(credentials);
        pop3EmailClient.start();
    }
}
