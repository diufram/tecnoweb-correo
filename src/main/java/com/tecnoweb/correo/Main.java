/*
 * Helpdesk Mail System
 * Main application entry point (POP3 / SMTP daemon without web server)
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.EmailTestService;
import com.tecnoweb.correo.shared.infra.email.Pop3MailListener;
import com.tecnoweb.correo.shared.infra.email.SmtpFifoQueue;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {

    private static ScheduledExecutorService scheduler;

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);
        Thread.setDefaultUncaughtExceptionHandler(
                (thread, ex) -> AppLogger.error("SYSTEM", "Uncaught exception in thread " + thread.getName(), ex));

        AppLogger.info("SYSTEM", "Starting Helpdesk Mail System v1.0");
        AppLogger.info("SYSTEM", "POP3 polling every 5s | SMTP on demand (Spring Web disabled)");

        HibernateUtil.getEntityManager().close();
        AppLogger.success("DATABASE", "PostgreSQL connection verified");

        if (hasArg(args, "--test-email")) {
            String email = valueAfter(args, "--test-email");
            if (email == null || email.isBlank()) {
                AppLogger.error("EMAIL", "Usage: --test-email user@example.com");
                HibernateUtil.close();
                return;
            }
            try {
                new EmailTestService().sendTestEmail(email);
            } finally {
                HibernateUtil.close();
            }
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(Main::shutdown, "shutdown-hook"));

        Pop3MailListener mailListener = new Pop3MailListener();
        SmtpFifoQueue mailQueue = SmtpFifoQueue.getInstance();
        scheduler = Executors.newScheduledThreadPool(2);
        scheduler.scheduleAtFixedRate(mailListener::run, 0, 5, TimeUnit.SECONDS);
        scheduler.scheduleWithFixedDelay(mailQueue::processQueue, 5, 5, TimeUnit.SECONDS);

        AppLogger.success("SYSTEM", "Pop3MailListener & SmtpFifoQueue active");
    }

    private static boolean hasArg(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (flag.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static String valueAfter(String[] args, String flag) {
        if (args == null) {
            return null;
        }
        for (int i = 0; i < args.length - 1; i++) {
            if (flag.equalsIgnoreCase(args[i])) {
                return args[i + 1];
            }
        }
        return null;
    }

    public static void shutdown() {
        AppLogger.info("SYSTEM", "Shutting down Helpdesk Mail System");
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException ex) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        HibernateUtil.close();
        AppLogger.info("SYSTEM", "Shutdown completed");
    }
}
