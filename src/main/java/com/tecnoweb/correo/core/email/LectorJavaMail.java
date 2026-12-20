package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.Optional;
import java.util.function.Consumer;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Store;

public class LectorJavaMail implements LectorDeCorreo {
    @FunctionalInterface
    public interface AperturaDeBuzon {
        Store abrir() throws MessagingException;
    }

    private static final String CARPETA_ENTRADA = "INBOX";

    private final AperturaDeBuzon apertura;
    private final ExtractorCorreo extractor;
    private final Logger logger;
    private final PoliticaDeBuzon politica;

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger) {
        this(apertura, extractor, logger, new PoliticaBorrarProcesados());
    }

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger,
            PoliticaDeBuzon politica) {
        this.apertura = apertura;
        this.extractor = extractor;
        this.logger = logger;
        this.politica = politica;
    }

    @Override
    public void leerPendientes(Consumer<CorreoRecibido> alRecibir) {
        Store almacen = null;
        Folder bandeja = null;
        try {
            almacen = apertura.abrir();
            bandeja = almacen.getFolder(CARPETA_ENTRADA);
            bandeja.open(Folder.READ_WRITE);
            for (Message mensaje : politica.pendientes(bandeja)) {
                procesar(mensaje, alRecibir);
            }
        } catch (MessagingException ex) {
            logger.error("Error al consultar el buzón: " + ex.getMessage(), ex);
        } finally {
            cerrar(bandeja, almacen);
        }
    }

    @Override
    public int contarPendientes() {
        Store almacen = null;
        Folder bandeja = null;
        try {
            almacen = apertura.abrir();
            bandeja = almacen.getFolder(CARPETA_ENTRADA);
            bandeja.open(Folder.READ_ONLY);
            return politica.contarPendientes(bandeja);
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo consultar el buzón: " + ex.getMessage(), ex);
        } finally {
            cerrar(bandeja, almacen);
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
            logger.informar("correo recibido de " + correo.remitente() + " con asunto '" + correo.asunto() + "'");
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
