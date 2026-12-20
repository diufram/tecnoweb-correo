package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Store;

public class LectorJavaMail implements LectorDeCorreo {
    @FunctionalInterface
    public interface AperturaDeBuzon {
        Store abrir() throws MessagingException;
    }

    /** Decide qué carpetas del buzón se revisan. */
    @FunctionalInterface
    public interface Carpetas {
        List<String> de(Store almacen) throws MessagingException;
    }

    private static final String CARPETA_ENTRADA = "INBOX";
    private static final Pattern NOMBRE_DE_COMANDO = Pattern.compile("^\\s*([A-Za-z]+(?:_[A-Za-z]+)*)\\s*\\[");
    private static final Carpetas SOLO_ENTRADA = almacen -> List.of(CARPETA_ENTRADA);

    private final AperturaDeBuzon apertura;
    private final ExtractorCorreo extractor;
    private final Logger logger;
    private final PoliticaDeBuzon politica;
    private final Carpetas carpetas;

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger) {
        this(apertura, extractor, logger, new PoliticaBorrarProcesados());
    }

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger,
            PoliticaDeBuzon politica) {
        this(apertura, extractor, logger, politica, SOLO_ENTRADA);
    }

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger,
            PoliticaDeBuzon politica, Carpetas carpetas) {
        this.apertura = apertura;
        this.extractor = extractor;
        this.logger = logger;
        this.politica = politica;
        this.carpetas = carpetas;
    }

    @Override
    public void leerPendientes(Consumer<CorreoRecibido> alRecibir) {
        Store almacen;
        try {
            almacen = apertura.abrir();
        } catch (MessagingException ex) {
            logger.advertir("No se pudo conectar con el buzón (" + ex.getMessage()
                    + "); se reintentará en la siguiente revisión");
            return;
        }
        try {
            int recibidos = 0;
            boolean completa = true;
            for (String nombre : carpetas.de(almacen)) {
                int leidos = leerCarpeta(almacen, nombre, alRecibir);
                if (leidos < 0) {
                    completa = false;
                } else {
                    recibidos += leidos;
                }
            }
            if (completa) {
                informarRevision(recibidos);
            }
        } catch (MessagingException ex) {
            logger.error("Error al consultar el buzón: " + ex.getMessage(), ex);
        } finally {
            cerrar(null, almacen);
        }
    }

    private void informarRevision(int recibidos) {
        if (recibidos == 0) {
            logger.informar("Buzón revisado correctamente: sin correos nuevos");
        } else {
            logger.exito("Buzón revisado correctamente: " + recibidos
                    + (recibidos == 1 ? " correo procesado" : " correos procesados"));
        }
    }

    /** Devuelve cuántos correos procesó, o -1 si no pudo revisar la carpeta. */
    private int leerCarpeta(Store almacen, String nombre, Consumer<CorreoRecibido> alRecibir) {
        Folder bandeja = null;
        try {
            bandeja = almacen.getFolder(nombre);
            bandeja.open(Folder.READ_WRITE);
            List<Message> pendientes = politica.pendientes(bandeja);
            for (Message mensaje : pendientes) {
                procesar(mensaje, alRecibir);
            }
            return pendientes.size();
        } catch (MessagingException ex) {
            logger.error("Error al consultar la carpeta " + nombre + ": " + ex.getMessage(), ex);
            return -1;
        } finally {
            cerrar(bandeja, null);
        }
    }

    @Override
    public int contarPendientes() {
        Store almacen = null;
        try {
            almacen = apertura.abrir();
            int total = 0;
            for (String nombre : carpetas.de(almacen)) {
                total += contarEnCarpeta(almacen, nombre);
            }
            return total;
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo consultar el buzón: " + ex.getMessage(), ex);
        } finally {
            cerrar(null, almacen);
        }
    }

    private int contarEnCarpeta(Store almacen, String nombre) throws MessagingException {
        Folder bandeja = null;
        try {
            bandeja = almacen.getFolder(nombre);
            bandeja.open(Folder.READ_ONLY);
            return politica.contarPendientes(bandeja);
        } finally {
            cerrar(bandeja, null);
        }
    }

    private void procesar(Message mensaje, Consumer<CorreoRecibido> alRecibir) {
        Optional<CorreoRecibido> correo = leer(mensaje);
        if (correo.isEmpty() || entregar(correo.get(), alRecibir)) {
            marcarComoProcesado(mensaje);
        }
    }

    private Optional<CorreoRecibido> leer(Message mensaje) {
        try {
            CorreoRecibido correo = extractor.extraer(mensaje);
            logger.informar("correo recibido de " + correo.remitente() + ": " + describirAsunto(correo.asunto()));
            if (correo.remitente().isBlank()) {
                logger.advertir("el correo " + correo.idMensaje() + " no tiene remitente, se descarta");
                return Optional.empty();
            }
            return Optional.of(correo);
        } catch (Exception ex) {
            logger.error("no se pudo leer el correo: " + ex.getMessage(), ex);
            return Optional.empty();
        }
    }

    /** El asunto puede llevar datos privados (el mensaje del chat, por ejemplo): en el log solo va el nombre del comando. */
    static String describirAsunto(String asunto) {
        if (asunto == null) {
            return "sin asunto";
        }
        Matcher comando = NOMBRE_DE_COMANDO.matcher(asunto);
        return comando.find() ? "comando " + comando.group(1).toUpperCase(Locale.ROOT)
                : "asunto sin formato de comando";
    }

    private boolean entregar(CorreoRecibido correo, Consumer<CorreoRecibido> alRecibir) {
        try {
            alRecibir.accept(correo);
            return true;
        } catch (RuntimeException ex) {
            logger.error("no se pudo guardar el correo " + correo.idMensaje() + "; se conserva en el buzón: "
                    + ex.getMessage(), ex);
            return false;
        }
    }

    private void marcarComoProcesado(Message mensaje) {
        try {
            politica.marcarComoProcesado(mensaje);
        } catch (MessagingException ex) {
            logger.advertir("no se pudo marcar el correo como procesado: " + ex.getMessage());
        }
    }

    private void cerrar(Folder bandeja, Store almacen) {
        try {
            if (bandeja != null && bandeja.isOpen()) {
                bandeja.close(politica.confirmarAlCerrar());
            }
            if (almacen != null && almacen.isConnected()) {
                almacen.close();
            }
        } catch (MessagingException ex) {
            logger.advertir("error al cerrar la conexión con el buzón: " + ex.getMessage());
        }
    }
}
