package com.tecnoweb.correo;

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

    private static Sistema sistema;
    private static ScheduledExecutorService planificador;
    private static Logger logger;

    public static void main(String[] args) {
        logger = ConfiguradorLogs.crearLogger("SYSTEM");
        Thread.setDefaultUncaughtExceptionHandler(
                (hilo, error) -> logger.error("Excepción no controlada en " + hilo.getName(), error));
        logger.informar("Iniciando el sistema de mesa de ayuda por correo");

        Function<String, String> entorno = Dotenv.configure().ignoreIfMissing().load()::get;
        sistema = Sistema.construir(entorno, logger);
        sistema.migraciones().aplicar();
        Runtime.getRuntime().addShutdownHook(new Thread(Main::apagar, "shutdown-hook"));

        long intervalo = intervaloEnSegundos(entorno);
        // Un solo hilo y espera fija entre revisiones: nunca hay dos lecturas del buzón a la vez,
        // y si una revisión tarda más que el intervalo, la siguiente no se encima.
        planificador = Executors.newSingleThreadScheduledExecutor(tarea -> new Thread(tarea, "lector-correo"));
        planificador.scheduleWithFixedDelay(sistema.servicioDeCorreo()::revisarBuzon, 0, intervalo, TimeUnit.SECONDS);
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
        sistema.conexion().close();
        logger.informar("Apagado completado");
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
