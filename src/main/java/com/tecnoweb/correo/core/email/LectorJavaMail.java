package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.Optional;
import java.util.function.Consumer;
import javax.mail.Flags;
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

    public LectorJavaMail(AperturaDeBuzon apertura, ExtractorCorreo extractor, Logger logger) {
        this.apertura = apertura;
        this.extractor = extractor;
        this.logger = logger;
    }

    @Override
    public void leerPendientes(Consumer<CorreoRecibido> alRecibir) {
        Store almacen = null;
        Folder bandeja = null;
        try {
            almacen = apertura.abrir();
            bandeja = almacen.getFolder(CARPETA_ENTRADA);
            bandeja.open(Folder.READ_WRITE);
            for (Message mensaje : bandeja.getMessages()) {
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
            return bandeja.getMessageCount();
        } catch (MessagingException ex) {
            throw new IllegalStateException("No se pudo consultar el buzón: " + ex.getMessage(), ex);
        } finally {
            cerrar(bandeja, almacen);
        }
    }

    private void procesar(Message mensaje, Consumer<CorreoRecibido> alRecibir) {
        if (estaBorrado(mensaje)) {
            return;
        }
        Optional<CorreoRecibido> correo = leer(mensaje);
        if (correo.isEmpty() || entregar(correo.get(), alRecibir)) {
            marcarComoBorrado(mensaje);
        }
    }

    private boolean estaBorrado(Message mensaje) {
        try {
            return mensaje.isSet(Flags.Flag.DELETED);
        } catch (MessagingException ex) {
            return false;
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

    private void marcarComoBorrado(Message mensaje) {
        try {
            mensaje.setFlag(Flags.Flag.DELETED, true);
        } catch (MessagingException ex) {
            logger.advertir("no se pudo marcar el correo como borrado: " + ex.getMessage());
        }
    }

    private void cerrar(Folder bandeja, Store almacen) {
        try {
            if (bandeja != null && bandeja.isOpen()) {
                bandeja.close(true);
            }
            if (almacen != null && almacen.isConnected()) {
                almacen.close();
            }
        } catch (MessagingException ex) {
            logger.advertir("error al cerrar la conexión con el buzón: " + ex.getMessage());
        }
    }
}
