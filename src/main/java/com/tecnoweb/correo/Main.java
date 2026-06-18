/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.seeders.DataSeeder;
import com.tecnoweb.correo.shared.infra.email.ConnectionMonitor;
import com.tecnoweb.correo.shared.infra.email.EmailTestService;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.MessageQueue;
import com.tecnoweb.correo.shared.infra.email.Pop3Handler;
import com.tecnoweb.correo.shared.infra.email.SmtpHandler;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import jakarta.persistence.EntityManager;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    private static ScheduledExecutorService scheduler;

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);

        AppLogger.boxStart("SISTEMA - Iniciando...");
        AppLogger.boxLine("Version", "SanaMed Mail System v1.0");
        AppLogger.boxLine("POP3", "mail.tecnoweb.org.bo:110 (cada 30s)");
        AppLogger.boxLine("SMTP", "mail.tecnoweb.org.bo:25 (cada 5s)");
        AppLogger.boxLine("Monitor", "Verificacion cada 60s");
        AppLogger.boxEnd("INFO", "Configuracion cargada");

        // Initialize Hibernate EARLY - this triggers its warnings before our first AppLogger output
        HibernateUtil.getEntityManager().close();
        AppLogger.success("DATABASE", "Conexion verificada");

        DataSeeder.seedIfEmpty();

        // Enviar correo de prueba si se pasa argumento
        if (args.length > 0 && !args[0].isBlank()) {
            EmailTestService emailTestService = new EmailTestService();
            emailTestService.enviarPrueba(args[0]);
            return;
        }

        MailCredentials credentials = new MailCredentials();
        MessageQueue messageQueue = new MessageQueue();

        scheduler = Executors.newScheduledThreadPool(3);

        scheduler.scheduleAtFixedRate(
            new Pop3Handler(credentials, messageQueue),
            0,
            30,
            TimeUnit.SECONDS
        );

        scheduler.scheduleAtFixedRate(
            new SmtpHandler(credentials, messageQueue),
            0,
            5,
            TimeUnit.SECONDS
        );

        scheduler.scheduleAtFixedRate(
            new ConnectionMonitor(),
            0,
            60,
            TimeUnit.SECONDS
        );

        AppLogger.boxStart("SISTEMA - Ejecutando");
        AppLogger.boxLine("POP3", "Hilo activo (cada 30s)");
        AppLogger.boxLine("SMTP", "Hilo activo (cada 5s)");
        AppLogger.boxLine("MONITOR", "Hilo activo (cada 60s)");
        AppLogger.boxEnd("SUCCESS", "Todos los servicios iniciados");
    }

    public static void shutdown() {
        if (scheduler != null) {
            scheduler.shutdown();
            AppLogger.success("SISTEMA", "Scheduler detenido");
        }
    }
}
