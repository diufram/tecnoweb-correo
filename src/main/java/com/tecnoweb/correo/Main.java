package com.tecnoweb.correo;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import com.tecnoweb.correo.modules.asignacion.AsignacionServicio;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.conversacion.ConversacionServicio;
import com.tecnoweb.correo.modules.faq.FaqRepositorio;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.indicador.IndicadorServicio;
import com.tecnoweb.correo.modules.notificacion.NotificacionRepositorio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.reporte.ReporteServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import com.tecnoweb.correo.modules.ticket.TicketServicio;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.email.Pop3MailListener;
import com.tecnoweb.correo.core.email.SmtpServicio;
import com.tecnoweb.correo.core.logging.Bitacora;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {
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

        Runtime.getRuntime().addShutdownHook(new Thread(Main::apagar, "shutdown-hook"));

        SmtpServicio smtpServicio = new SmtpServicio();
        Pop3MailListener mailListener = new Pop3MailListener(construirAnalizador(smtpServicio), smtpServicio);
        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(mailListener::run, 0, 5, TimeUnit.SECONDS);

        Bitacora.exito("SYSTEM", "Pop3MailListener activo");
    }

    private static AnalizadorLexico construirAnalizador(SmtpServicio smtpServicio) {
        UsuarioRepositorio usuarios = new UsuarioRepositorio();
        CategoriaRepositorio categorias = new CategoriaRepositorio();
        AsignacionRepositorio asignaciones = new AsignacionRepositorio();
        TicketRepositorio tickets = new TicketRepositorio();
        NotificacionServicio notificaciones =
                new NotificacionServicio(new NotificacionRepositorio(), asignaciones, smtpServicio);
        TicketServicio ticketServicio = new TicketServicio(tickets, new ConversacionRepositorio(), usuarios,
                asignaciones, categorias, notificaciones);
        AsignacionServicio asignacionServicio =
                new AsignacionServicio(tickets, usuarios, asignaciones, notificaciones);
        FaqRepositorio faqs = new FaqRepositorio();
        ConversacionRepositorio conversaciones = new ConversacionRepositorio();
        ConversacionServicio conversacionServicio = new ConversacionServicio(conversaciones, tickets, faqs);
        return new AnalizadorLexico(new UsuarioServicio(usuarios), new RolServicio(new RolRepositorio()),
                new FaqServicio(faqs), new CategoriaServicio(categorias), ticketServicio, asignacionServicio,
                notificaciones, conversacionServicio, new IndicadorServicio(tickets, conversaciones),
                new ReporteServicio(tickets, asignaciones, conversaciones));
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
