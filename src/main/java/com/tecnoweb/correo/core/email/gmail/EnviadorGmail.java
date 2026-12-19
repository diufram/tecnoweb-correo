package com.tecnoweb.correo.core.email.gmail;

import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.IOException;
import java.util.Properties;
import javax.mail.AuthenticationFailedException;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.SendFailedException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class EnviadorGmail implements EnviadorDeCorreo {
    private static final String CODIFICACION = "UTF-8";

    private final ConfiguracionGmail configuracion;
    private final TokenOAuthGoogle token;
    private final Logger logger;

    public EnviadorGmail(ConfiguracionGmail configuracion, TokenOAuthGoogle token, Logger logger) {
        this.configuracion = configuracion;
        this.token = token;
        this.logger = logger;
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml) {
        try {
            MimeMessage mensaje = armarMensaje(destinatario, asunto, cuerpoHtml);
            try (Transport transporte = Session.getInstance(armarPropiedades()).getTransport("smtp")) {
                transporte.connect(configuracion.servidorSmtp(), configuracion.puertoSmtp(), configuracion.correo(),
                        token.tokenDeAcceso());
                transporte.sendMessage(mensaje, mensaje.getAllRecipients());
            }
            logger.informar("Correo enviado a " + destinatario);
            return ResultadoEnvio.exito();
        } catch (AddressException | SendFailedException ex) {
            logger.error("Gmail rechazó el correo para " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorPermanente(ex.getMessage());
        } catch (AuthenticationFailedException | IOException ex) {
            logger.error("No se pudo autenticar con Gmail: " + ex.getMessage());
            return ResultadoEnvio.errorTransitorio(ex.getMessage());
        } catch (MessagingException ex) {
            logger.error("Error al enviar correo a " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorTransitorio(ex.getMessage());
        }
    }

    MimeMessage armarMensaje(String destinatario, String asunto, String cuerpoHtml) throws MessagingException {
        MimeMessage mensaje = new MimeMessage(Session.getInstance(new Properties()));
        mensaje.setFrom(new InternetAddress(configuracion.correo()));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario));
        mensaje.setSubject(asunto, CODIFICACION);
        mensaje.setContent(cuerpoHtml, "text/html; charset=" + CODIFICACION);
        mensaje.saveChanges();
        return mensaje;
    }

    private Properties armarPropiedades() {
        Properties propiedades = new Properties();
        propiedades.put("mail.smtp.auth", "true");
        propiedades.put("mail.smtp.starttls.enable", "true");
        propiedades.put("mail.smtp.starttls.required", "true");
        propiedades.put("mail.smtp.auth.mechanisms", "XOAUTH2");
        propiedades.put("mail.smtp.connectiontimeout", "10000");
        propiedades.put("mail.smtp.timeout", "10000");
        return propiedades;
    }
}
