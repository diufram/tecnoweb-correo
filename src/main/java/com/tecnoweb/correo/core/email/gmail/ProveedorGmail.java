package com.tecnoweb.correo.core.email.gmail;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ExtractorCorreo;
import com.tecnoweb.correo.core.email.LectorDeCorreo;
import com.tecnoweb.correo.core.email.LectorJavaMail;
import com.tecnoweb.correo.core.email.PoliticaMarcarLeidos;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.Properties;
import java.util.function.Function;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;

public class ProveedorGmail implements ProveedorDeCorreo {
    private static final String TIEMPO_ESPERA_MS = "10000";

    private final LectorDeCorreo lector;
    private final EnviadorDeCorreo enviador;

    public ProveedorGmail(Function<String, String> entorno, Logger logger) {
        ConfiguracionGmail configuracion = ConfiguracionGmail.desde(entorno);
        ExtractorCorreo extractor = new ExtractorCorreo();
        this.lector = new LectorJavaMail(() -> abrirImap(configuracion), extractor, logger.paraOrigen("GMAIL-IMAP"),
                new PoliticaMarcarLeidos(Comando::tieneFormato, extractor));
        this.enviador = new EnviadorGmail(configuracion, logger.paraOrigen("GMAIL-SMTP"));
    }

    @Override
    public LectorDeCorreo lector() {
        return lector;
    }

    @Override
    public EnviadorDeCorreo enviador() {
        return enviador;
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
