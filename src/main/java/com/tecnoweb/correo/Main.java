/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.ConnectionMonitor;
import com.tecnoweb.correo.shared.infra.email.EmailTestService;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.MessageQueue;
import com.tecnoweb.correo.shared.infra.email.Pop3Handler;
import com.tecnoweb.correo.shared.infra.email.SmtpHandler;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    private static ScheduledExecutorService scheduler;

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);

        AppLogger.info("SISTEMA", "Iniciando SanaMed Mail System v1.0");
        AppLogger.info("SISTEMA", "POP3 mail.tecnoweb.org.bo:110 cada 30s");
        AppLogger.info("SISTEMA", "SMTP mail.tecnoweb.org.bo:25 cada 5s");
        AppLogger.info("SISTEMA", "Monitor cada 60s");

        // Initialize Hibernate EARLY - this triggers its warnings before our first
        // AppLogger output
        HibernateUtil.getEntityManager().close();
        AppLogger.success("DATABASE", "Conexion verificada");

        if (hasArg(args, "--test-email")) {
            String email = valueAfter(args, "--test-email");
            if (email == null || email.isBlank()) {
                AppLogger.error("EMAIL", "Uso: --test-email correo@ejemplo.com");
                return;
            }
            EmailTestService emailTestService = new EmailTestService();
            emailTestService.enviarPrueba(email);
            return;
        }

        MailCredentials credentials = new MailCredentials();
        MessageQueue messageQueue = new MessageQueue();

        scheduler = Executors.newScheduledThreadPool(3);

        scheduler.scheduleAtFixedRate(
                new Pop3Handler(credentials, messageQueue),
                0,
                30,
                TimeUnit.SECONDS);

        scheduler.scheduleAtFixedRate(
                new SmtpHandler(credentials, messageQueue),
                0,
                5,
                TimeUnit.SECONDS);

        scheduler.scheduleAtFixedRate(
                new ConnectionMonitor(),
                0,
                60,
                TimeUnit.SECONDS);

        AppLogger.success("SISTEMA", "Servicios iniciados: POP3, SMTP y MONITOR");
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

    public static void shutdown() {
        if (scheduler != null) {
            scheduler.shutdown();
            AppLogger.success("SISTEMA", "Scheduler detenido");
        }
    }
}
