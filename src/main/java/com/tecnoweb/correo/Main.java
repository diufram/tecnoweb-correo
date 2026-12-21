package com.tecnoweb.correo;

import com.tecnoweb.correo.core.database.ErrorBaseDatos;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import io.github.cdimascio.dotenv.Dotenv;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

public class Main {
    private static final String VARIABLE_INTERVALO = "MAIL_INTERVALO_SEGUNDOS";
    private static final long INTERVALO_POR_DEFECTO_SEGUNDOS = 5;
    private static final long ESPERA_AL_APAGAR_SEGUNDOS = 30;
    private static final long INTERVALO_DE_REINTENTOS_SEGUNDOS = 15;
    private static final long INTERVALO_DE_INACTIVIDAD_MINUTOS = 10;
    private static final String VARIABLE_DIAS_DE_CIERRE = "CIERRE_AUTOMATICO_DIAS";
    private static final int DIAS_DE_CIERRE_POR_DEFECTO = 3;
    private static final long INTERVALO_DE_CIERRE_MINUTOS = 60;

    private static Sistema sistema;
    private static ScheduledExecutorService planificador;
    private static ScheduledExecutorService tareasDeFondo;
    private static Logger logger;
    private static int diasDeCierre;

    public static void main(String[] args) {
        logger = ConfiguradorLogs.crearLogger("SYSTEM");
        Thread.setDefaultUncaughtExceptionHandler(
                (hilo, error) -> logger.error("Excepción no controlada en " + hilo.getName(), error));
        logger.informar("Iniciando el sistema de mesa de ayuda por correo");

        Function<String, String> entorno = Dotenv.configure().ignoreIfMissing().load()::get;
        sistema = Sistema.construir(entorno, logger);
        try {
            sistema.migraciones().aplicar();
        } catch (RuntimeException ex) {
            if (ErrorBaseDatos.esErrorDeConexionODestino(ex)) {
                logger.error(ErrorBaseDatos.describirFalloDeConexion(ex, sistema.migraciones().configuracion()), ex);
            } else {
                logger.error("No se pudieron aplicar las migraciones de la base de datos en "
                        + ErrorBaseDatos.ubicacionDe(ex) + " | Causa: " + ErrorBaseDatos.describirCausaRaiz(ex), ex);
            }
            sistema.conexion().close();
            System.exit(1);
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(Main::apagar, "shutdown-hook"));

        long intervalo = intervaloEnSegundos(entorno);
        diasDeCierre = diasDeCierre(entorno);
        // Un solo hilo y espera fija entre revisiones: nunca hay dos lecturas del buzón a la vez,
        // y si una revisión tarda más que el intervalo, la siguiente no se encima.
        planificador = Executors.newSingleThreadScheduledExecutor(tarea -> new Thread(tarea, "lector-correo"));
        planificador.scheduleWithFixedDelay(sistema.servicioDeCorreo()::revisarBuzon, 0, intervalo, TimeUnit.SECONDS);
        // Tareas ligeras en otro hilo para que una revisión lenta del buzón no las retrase.
        tareasDeFondo = Executors.newSingleThreadScheduledExecutor(tarea -> new Thread(tarea, "tareas-de-fondo"));
        tareasDeFondo.scheduleWithFixedDelay(sistema.colaDeReintentos()::reintentar,
                INTERVALO_DE_REINTENTOS_SEGUNDOS, INTERVALO_DE_REINTENTOS_SEGUNDOS, TimeUnit.SECONDS);
        tareasDeFondo.scheduleWithFixedDelay(Main::cerrarConversacionesInactivas,
                INTERVALO_DE_INACTIVIDAD_MINUTOS, INTERVALO_DE_INACTIVIDAD_MINUTOS, TimeUnit.MINUTES);
        tareasDeFondo.scheduleWithFixedDelay(Main::cerrarTicketsResueltos, 0, INTERVALO_DE_CIERRE_MINUTOS,
                TimeUnit.MINUTES);
        logger.exito("Sistema listo. Revisando el buzón cada " + intervalo + " s con el proveedor "
                + entorno.apply("MAIL_PROVIDER") + ".");
    }

    public static void apagar() {
        logger.informar("Apagando el sistema");
        if (planificador != null) {
            planificador.shutdown();
            try {
                if (!planificador.awaitTermination(ESPERA_AL_APAGAR_SEGUNDOS, TimeUnit.SECONDS)) {
                    logger.advertir("La revisión del buzón no terminó a tiempo; se interrumpe");
                    planificador.shutdownNow();
                }
            } catch (InterruptedException ex) {
                planificador.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (tareasDeFondo != null) {
            tareasDeFondo.shutdownNow();
        }
        sistema.conexion().close();
        logger.informar("Apagado completado");
    }

    /** Nunca lanza: si una tarea programada lanza, el planificador la cancela para siempre. */
    private static void cerrarConversacionesInactivas() {
        try {
            int cerradas = sistema.interacciones().cerrarInactivas();
            if (cerradas > 0) {
                logger.informar("Conversaciones cerradas por inactividad: " + cerradas);
            }
        } catch (RuntimeException ex) {
            registrarErrorDeTarea("cerrar conversaciones inactivas", ex);
        }
    }

    /** Nunca lanza, por la misma razón que el cierre de conversaciones. */
    private static void cerrarTicketsResueltos() {
        try {
            int cerrados = sistema.tickets().cerrarResueltos(diasDeCierre);
            if (cerrados > 0) {
                logger.informar("Tickets resueltos cerrados automáticamente: " + cerrados);
            }
        } catch (RuntimeException ex) {
            registrarErrorDeTarea("cerrar tickets resueltos automáticamente", ex);
        }
    }

    private static void registrarErrorDeTarea(String tarea, RuntimeException ex) {
        if (ErrorBaseDatos.esErrorDeConexionODestino(ex)) {
            logger.error(ErrorBaseDatos.describirFalloDeConexion(ex, sistema.migraciones().configuracion()), ex);
            return;
        }
        logger.error("Falló la tarea para " + tarea + " en " + ErrorBaseDatos.ubicacionDe(ex)
                + " | Causa: " + ErrorBaseDatos.describirCausaRaiz(ex), ex);
    }

    static int diasDeCierre(Function<String, String> entorno) {
        String valor = entorno.apply(VARIABLE_DIAS_DE_CIERRE);
        if (valor == null || valor.isBlank()) {
            return DIAS_DE_CIERRE_POR_DEFECTO;
        }
        try {
            int dias = Integer.parseInt(valor.trim());
            if (dias < 1) {
                throw new NumberFormatException();
            }
            return dias;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(VARIABLE_DIAS_DE_CIERRE + " debe ser un entero mayor a 0 y vale '"
                    + valor + "'");
        }
    }

    static long intervaloEnSegundos(Function<String, String> entorno) {
        String valor = entorno.apply(VARIABLE_INTERVALO);
        if (valor == null || valor.isBlank()) {
            return INTERVALO_POR_DEFECTO_SEGUNDOS;
        }
        try {
            long segundos = Long.parseLong(valor.trim());
            if (segundos < 1) {
                throw new NumberFormatException();
            }
            return segundos;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(VARIABLE_INTERVALO + " debe ser un entero mayor a 0 y vale '"
                    + valor + "'");
        }
    }
}
