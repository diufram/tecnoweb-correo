/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.EmailTestService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class Main {

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);

        AppLogger.info("SISTEMA", "Iniciando SanaMed Mail System v1.0");
        AppLogger.info("SISTEMA", "POP3 mail.tecnoweb.org.bo:110 cada 30s");
        AppLogger.info("SISTEMA", "SMTP mail.tecnoweb.org.bo:25 cada 5s");
        AppLogger.info("SISTEMA", "Monitor cada 60s");

        HibernateUtil.getEntityManager().close();
        AppLogger.success("DATABASE", "Conexion verificada");

        if (hasArg(args, "--test-email")) {
            String email = valueAfter(args, "--test-email");
            if (email == null || email.isBlank()) {
                AppLogger.error("EMAIL", "Uso: --test-email correo@ejemplo.com");
                return;
            }
            new EmailTestService().enviarPrueba(email);
            return;
        }

        SpringApplication.run(Main.class, args);
        AppLogger.success("SISTEMA", "Servidor Spring Boot activo en puerto 8080");
    }

    private static boolean hasArg(String[] args, String expected) {
        for (String arg : args) {
            if (expected.equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private static String valueAfter(String[] args, String expected) {
        for (int i = 0; i < args.length - 1; i++) {
            if (expected.equals(args[i])) {
                return args[i + 1];
            }
        }
        return null;
    }
}

