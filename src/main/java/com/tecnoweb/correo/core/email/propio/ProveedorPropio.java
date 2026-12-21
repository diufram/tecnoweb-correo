package com.tecnoweb.correo.core.email.propio;

import com.tecnoweb.correo.core.adjuntos.ConfiguracionAdjuntos;
import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ExtractorCorreo;
import com.tecnoweb.correo.core.email.LectorDeCorreo;
import com.tecnoweb.correo.core.email.LectorJavaMail;
import com.tecnoweb.correo.core.email.PoliticaBorrarProcesados;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.Properties;
import java.util.function.Function;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;

public class ProveedorPropio implements ProveedorDeCorreo {
    private final LectorDeCorreo lector;
    private final EnviadorDeCorreo enviador;
    private final String correoDelSistema;

    public ProveedorPropio(Function<String, String> entorno, Logger logger) {
        ConfiguracionServidorPropio configuracion = ConfiguracionServidorPropio.desde(entorno);
        this.lector = new LectorJavaMail(() -> abrirPop3(configuracion),
                new ExtractorCorreo(ConfiguracionAdjuntos.desde(entorno).maximoBytes()),
                logger.paraOrigen("POP3"), new PoliticaBorrarProcesados());
        this.enviador = new EnviadorSmtp(configuracion, logger.paraOrigen("SMTP"));
        this.correoDelSistema = configuracion.correo();
    }

    @Override
    public String correoDelSistema() {
        return correoDelSistema;
    }

    @Override
    public LectorDeCorreo lector() {
        return lector;
    }

    @Override
    public EnviadorDeCorreo enviador() {
        return enviador;
    }

    private static Store abrirPop3(ConfiguracionServidorPropio configuracion) throws MessagingException {
        Properties propiedades = new Properties();
        String tiempoDeEspera = String.valueOf(configuracion.tiempoEsperaMs());
        propiedades.put("mail.pop3.connectiontimeout", tiempoDeEspera);
        propiedades.put("mail.pop3.timeout", tiempoDeEspera);
        Store almacen = Session.getInstance(propiedades).getStore("pop3");
        almacen.connect(configuracion.servidor(), configuracion.puertoPop3(), configuracion.usuario(),
                configuracion.contrasenia());
        return almacen;
    }
}
