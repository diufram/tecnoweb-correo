package com.tecnoweb.correo.core.email.gmail;

import com.tecnoweb.correo.core.adjuntos.ConfiguracionAdjuntos;
import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ExtractorCorreo;
import com.tecnoweb.correo.core.email.LectorDeCorreo;
import com.tecnoweb.correo.core.email.LectorJavaMail;
import com.tecnoweb.correo.core.email.PoliticaMarcarLeidos;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.logging.Logger;
import com.sun.mail.imap.IMAPFolder;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;
import javax.mail.Folder;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;

public class ProveedorGmail implements ProveedorDeCorreo {
    private static final String CARPETA_ENTRADA = "INBOX";
    private static final String CARPETA_SPAM_POR_DEFECTO = "[Gmail]/Spam";
    private static final String TIEMPO_ESPERA_MS = "10000";
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final LectorDeCorreo lector;
    private final EnviadorDeCorreo enviador;
    private final String correoDelSistema;
    private final PoliticaMarcarLeidos politica;

    public ProveedorGmail(Function<String, String> entorno, Logger logger) {
        ConfiguracionGmail configuracion = ConfiguracionGmail.desde(entorno);
        Logger loggerImap = logger.paraOrigen("GMAIL-IMAP");
        this.politica = politicaSegun(configuracion, loggerImap);
        this.lector = new LectorJavaMail(() -> abrirImap(configuracion),
                new ExtractorCorreo(ConfiguracionAdjuntos.desde(entorno).maximoBytes()), loggerImap, politica,
                ProveedorGmail::carpetasARevisar);
        this.enviador = new EnviadorGmail(configuracion, logger.paraOrigen("GMAIL-SMTP"));
        this.correoDelSistema = configuracion.correo();
    }

    @Override
    public String correoDelSistema() {
        return correoDelSistema;
    }

    public PoliticaMarcarLeidos politica() {
        return politica;
    }

    private static PoliticaMarcarLeidos politicaSegun(ConfiguracionGmail configuracion, Logger logger) {
        if (!configuracion.soloNuevos()) {
            logger.informar("Se procesarán todos los correos no leídos de la bandeja (GMAIL_SOLO_NUEVOS=false)");
            return new PoliticaMarcarLeidos();
        }
        Instant arranque = Instant.now();
        logger.informar("Solo se procesarán los correos no leídos recibidos desde "
                + FORMATO_HORA.format(arranque.atZone(ZoneId.systemDefault())));
        return new PoliticaMarcarLeidos(arranque);
    }

    @Override
    public LectorDeCorreo lector() {
        return lector;
    }

    @Override
    public EnviadorDeCorreo enviador() {
        return enviador;
    }

    /** Revisa la bandeja de entrada y la carpeta de spam, donde Gmail suele enviar los comandos de remitentes nuevos. */
    private static List<String> carpetasARevisar(Store almacen) throws MessagingException {
        List<String> carpetas = new ArrayList<>(List.of(CARPETA_ENTRADA));
        carpetas.add(carpetaDeSpam(almacen));
        return carpetas;
    }

    private static String carpetaDeSpam(Store almacen) throws MessagingException {
        for (Folder carpeta : almacen.getDefaultFolder().list("*")) {
            if (carpeta instanceof IMAPFolder imap && Arrays.asList(imap.getAttributes()).contains("\\Junk")) {
                return carpeta.getFullName();
            }
        }
        return CARPETA_SPAM_POR_DEFECTO;
    }

    private static Store abrirImap(ConfiguracionGmail configuracion) throws MessagingException {
        Properties propiedades = new Properties();
        propiedades.put("mail.imaps.ssl.enable", "true");
        propiedades.put("mail.imaps.peek", "true");
        propiedades.put("mail.imaps.connectiontimeout", TIEMPO_ESPERA_MS);
        propiedades.put("mail.imaps.timeout", TIEMPO_ESPERA_MS);
        Store almacen = Session.getInstance(propiedades).getStore("imaps");
        almacen.connect(configuracion.servidorImap(), configuracion.puertoImap(), configuracion.correo(),
                configuracion.contrasenia());
        return almacen;
    }
}
