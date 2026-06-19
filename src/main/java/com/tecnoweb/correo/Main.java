/*
 * Sistema Inventario SanaMed
 * Punto de entrada principal del sistema
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.EmailTestService;
import com.tecnoweb.correo.shared.infra.email.HiloPOPServer;
import com.tecnoweb.correo.shared.infra.http.CallbackHttpServer;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {

    private static ScheduledExecutorService scheduler;
    private static CallbackHttpServer callbackHttpServer;

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);

        AppLogger.info("SISTEMA", "Iniciando SanaMed Mail System v1.0");
        AppLogger.info("SISTEMA", "POP3 mail.tecnoweb.org.bo:110 cada 5s");
        AppLogger.info("SISTEMA", "SMTP mail.tecnoweb.org.bo:25 bajo demanda");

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

        HiloPOPServer hiloPOPServer = new HiloPOPServer();
        callbackHttpServer = new CallbackHttpServer();
        callbackHttpServer.start();

        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(
                hiloPOPServer::run,
                0,
                5,
                TimeUnit.SECONDS);
        AppLogger.success("SISTEMA", "Hilo HiloPOPServer activo");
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
        if (callbackHttpServer != null) {
            callbackHttpServer.stop();
        }
    }
}
