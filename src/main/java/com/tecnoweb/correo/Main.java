/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.client.ClientPOP3;
import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import jakarta.persistence.EntityManager;
import java.util.logging.Logger;

public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        LoggingConfigurator.configure();

        EntityManager em = null;
        try {
            em = HibernateUtil.getEntityManager();
            LOGGER.info("Conexion a la base de datos verificada.");
        } finally {
            if (em != null && em.isOpen()) {
                em.close();
            }
        }

        CredentialDTO credentialDTO = new CredentialDTO();
        ClientPOP3 clientePOP3 = new ClientPOP3(credentialDTO);
        clientePOP3.iniciar();
    }
}
