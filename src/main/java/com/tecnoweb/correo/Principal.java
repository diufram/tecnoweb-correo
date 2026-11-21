/*
 * Helpdesk Mail System
 * Principal application entry point (POP3 / SMTP daemon without web server)
 */
package com.tecnoweb.correo;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.comandos.AyudaServicio;
import com.tecnoweb.correo.core.comandos.ServicioComandos;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.email.ServicioPruebaCorreo;
import com.tecnoweb.correo.core.email.Pop3MailListener;
import com.tecnoweb.correo.core.email.ServicioSmtp;
import com.tecnoweb.correo.core.logging.Bitacora;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Principal {

    private static ScheduledExecutorService scheduler;

    public static void main(String[] args) {
        ConfiguradorLogs.configurar();
        Bitacora.configurar(true);
        Thread.setDefaultUncaughtExceptionHandler(
                (thread, ex) -> Bitacora.error("SYSTEM", "Uncaught exception in thread " + thread.getName(), ex));

        Bitacora.informar("SYSTEM", "Starting Helpdesk Mail System v1.0");
        Bitacora.informar("SYSTEM", "POP3 polling every 5s | SMTP on demand (Spring Web disabled)");

        ConexionBd.getGestorEntidades().close();
        Bitacora.exito("DATABASE", "PostgreSQL connection verified");

        if (tieneArgumento(args, "--test-email")) {
            String email = valorDespuesDe(args, "--test-email");
            if (email == null || email.isBlank()) {
                Bitacora.error("EMAIL", "Usage: --test-email user@example.com");
                ConexionBd.close();
                return;
            }
            try {
                new ServicioPruebaCorreo().enviarCorreoPrueba(email);
            } finally {
                ConexionBd.close();
            }
            return;
        }

        Runtime.getRuntime().addShutdownHook(new Thread(Principal::apagar, "shutdown-hook"));

        Pop3MailListener mailListener = new Pop3MailListener(construirAnalizador(), new ServicioSmtp());
        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(mailListener::run, 0, 5, TimeUnit.SECONDS);

        Bitacora.exito("SYSTEM", "Pop3MailListener activo");
    }

    /** Arma los servicios de cada módulo y el analizador que los recorre para atender los comandos. */
    private static AnalizadorLexico construirAnalizador() {
        RolServicio rolServicio = new RolServicio(new RolRepositorio());
        UsuarioServicio usuarioServicio = new UsuarioServicio(new UsuarioRepositorio(), rolServicio);

        List<ServicioComandos> servicios = new ArrayList<>();
        servicios.add(new AyudaServicio(() -> servicios, usuarioServicio));
        servicios.add(usuarioServicio);
        return new AnalizadorLexico(servicios);
    }

    private static boolean tieneArgumento(String[] args, String flag) {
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

    private static String valorDespuesDe(String[] args, String flag) {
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

    public static void apagar() {
        Bitacora.informar("SYSTEM", "Shutting down Helpdesk Mail System");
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
        ConexionBd.close();
        Bitacora.informar("SYSTEM", "Shutdown completed");
    }
}
