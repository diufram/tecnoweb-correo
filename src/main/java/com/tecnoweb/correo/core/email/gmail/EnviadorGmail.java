package com.tecnoweb.correo.core.email.gmail;

import com.tecnoweb.correo.core.email.ArmadorDeMensaje;
import com.tecnoweb.correo.core.email.CorreoSaliente;
import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.Properties;
import javax.mail.AuthenticationFailedException;
import javax.mail.MessagingException;
import javax.mail.SendFailedException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.AddressException;
import javax.mail.internet.MimeMessage;

public class EnviadorGmail implements EnviadorDeCorreo {
    private final ArmadorDeMensaje armador = new ArmadorDeMensaje();
    private final ConfiguracionGmail configuracion;
    private final Logger logger;

    public EnviadorGmail(ConfiguracionGmail configuracion, Logger logger) {
        this.configuracion = configuracion;
        this.logger = logger;
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml) {
        return enviar(destinatario, asunto, cuerpoHtml, null);
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml, String enRespuestaA) {
        return enviar(new CorreoSaliente(destinatario, asunto, cuerpoHtml, enRespuestaA));
    }

    @Override
    public ResultadoEnvio enviar(CorreoSaliente correo) {
        String destinatario = correo.destinatario();
        try {
            MimeMessage mensaje = armador.armar(configuracion.correo(), correo);
            try (Transport transporte = Session.getInstance(armarPropiedades()).getTransport("smtp")) {
                transporte.connect(configuracion.servidorSmtp(), configuracion.puertoSmtp(), configuracion.correo(),
                        configuracion.contrasenia());
                transporte.sendMessage(mensaje, mensaje.getAllRecipients());
            }
            logger.informar("Correo enviado a " + destinatario);
            return ResultadoEnvio.exito();
        } catch (AddressException | SendFailedException ex) {
            logger.error("Gmail rechazó el correo para " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorPermanente(ex.getMessage());
        } catch (AuthenticationFailedException ex) {
            logger.error("No se pudo autenticar con Gmail: " + ex.getMessage());
            return ResultadoEnvio.errorTransitorio(ex.getMessage());
        } catch (MessagingException ex) {
            logger.error("Error al enviar correo a " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorTransitorio(ex.getMessage());
        }
    }

    MimeMessage armarMensaje(String destinatario, String asunto, String cuerpoHtml) throws MessagingException {
        return armador.armar(configuracion.correo(), destinatario, asunto, cuerpoHtml);
    }

    private Properties armarPropiedades() {
        Properties propiedades = new Properties();
        propiedades.put("mail.smtp.auth", "true");
        propiedades.put("mail.smtp.starttls.enable", "true");
        propiedades.put("mail.smtp.starttls.required", "true");
        propiedades.put("mail.smtp.connectiontimeout", "10000");
        propiedades.put("mail.smtp.timeout", "10000");
        return propiedades;
    }
}
