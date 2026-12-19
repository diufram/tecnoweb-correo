package com.tecnoweb.correo.core.email.gmail;

import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ExtractorCorreo;
import com.tecnoweb.correo.core.email.LectorDeCorreo;
import com.tecnoweb.correo.core.email.LectorJavaMail;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Clock;
import java.util.Properties;
import java.util.function.Function;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;

public class ProveedorGmail implements ProveedorDeCorreo {
    private final LectorDeCorreo lector;
    private final EnviadorDeCorreo enviador;

    public ProveedorGmail(Function<String, String> entorno, Logger logger) {
        ConfiguracionGmail configuracion = ConfiguracionGmail.desde(entorno);
        TokenOAuthGoogle token = new TokenOAuthGoogle(configuracion, HttpClient.newHttpClient(), Clock.systemUTC());
        this.lector = new LectorJavaMail(() -> abrirImap(configuracion, token), new ExtractorCorreo(),
                logger.paraOrigen("GMAIL-IMAP"));
        this.enviador = new EnviadorGmail(configuracion, token, logger.paraOrigen("GMAIL-SMTP"));
    }

    @Override
    public LectorDeCorreo lector() {
        return lector;
    }

    @Override
    public EnviadorDeCorreo enviador() {
        return enviador;
    }

    private static Store abrirImap(ConfiguracionGmail configuracion, TokenOAuthGoogle token)
            throws MessagingException {
        Properties propiedades = new Properties();
        propiedades.put("mail.imaps.ssl.enable", "true");
        propiedades.put("mail.imaps.auth.mechanisms", "XOAUTH2");
        propiedades.put("mail.imaps.connectiontimeout", "10000");
        propiedades.put("mail.imaps.timeout", "10000");
        Store almacen = Session.getInstance(propiedades).getStore("imaps");
        try {
            almacen.connect(configuracion.servidorImap(), configuracion.puertoImap(), configuracion.correo(),
                    token.tokenDeAcceso());
        } catch (IOException ex) {
            throw new MessagingException("No se pudo obtener el token de Gmail: " + ex.getMessage(), ex);
        }
        return almacen;
    }
}
