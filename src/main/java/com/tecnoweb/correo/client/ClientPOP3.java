/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.client;

import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.dato.MessageDTO;
import com.tecnoweb.correo.handler.HanddlerMessage;

import java.io.IOException;
import java.util.Properties;
import javax.mail.*;
import javax.mail.internet.InternetAddress;

/**
 *
 * @author USER
 */
public class ClientPOP3 {
    private CredentialDTO credencial;

    public ClientPOP3(CredentialDTO credentialDTO) {
        this.credencial = credentialDTO;// El puerto predeterminado para POP3 es 110
    }

    public void iniciar() {
        while (true) {
            try {
                procesarMensaje();
            } catch (Exception e) {
                System.out.println("POP3 error: " + e.getMessage());
            }

            try {
                Thread.sleep(5000);
            } catch (InterruptedException ignored) {}
        }
    }

    public void procesarMensaje() throws Exception {
        Store store = null;
        Folder folder = null;
        try {
            System.out.println("Intentando conectar al servidor...");

            Properties properties = new Properties();
            properties.put("mail.pop3.host", credencial.getMail_host());
            properties.put("mail.pop3.port", credencial.getPort_pop3());
            properties.put("mail.pop3.auth", "true");

            Session session = Session.getDefaultInstance(properties);
            store = session.getStore("pop3");
            store.connect(credencial.getMail_host(), credencial.getPort_pop3(), credencial.getMail_user(), credencial.getMail_pass());
            folder = store.getFolder("INBOX");
            folder.open(Folder.READ_WRITE);

            Message[] messages = folder.getMessages();
            System.out.println("Cantidad de mensajes..." + messages.length);

            if (messages.length == 0) return;

            for (int i = 0; i < messages.length; i++) {
                Message message = messages[i];
                try {
                    String from = ((InternetAddress) message.getFrom()[0]).getAddress();
                    String subject = message.getSubject();
                    String body = getTextFromMessage(message);

                    System.out.println("Procesando mensaje " + (i + 1) + " de " + messages.length);
                    System.out.println("De: " + from);
                    System.out.println("Cuerpo: " + body);

                    String receptor = from;
                    String asunto = subject;
                    String cuerpo = body;
                    System.out.println("receptor: " + receptor);
                    System.out.println("asunto: " + asunto);
                    System.out.println("cuerpo: " + cuerpo);

                    MessageDTO mensaje = new MessageDTO(receptor, asunto);
                    HanddlerMessage handdlerMessage = new HanddlerMessage(credencial, mensaje);
                    handdlerMessage.responderMensaje();
                } catch (Exception e) {
                    System.out.println("Error al procesar mensaje: " + e.getMessage());
                } finally {
                    try {
                        message.setFlag(Flags.Flag.DELETED, true);
                    } catch (Exception e) {
                        System.out.println("No se pudo marcar el mensaje como eliminado: " + e.getMessage());
                    }
                }
            }

        } finally {
            if (folder != null && folder.isOpen()) folder.close(true);
            if (store != null && store.isConnected()) store.close();
        }
    }

    private static String getTextFromMessage(Message message) throws MessagingException, IOException {
        if (message.isMimeType("text/plain")) {
            return message.getContent().toString();
        } else if (message.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) message.getContent();
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                if (bodyPart.isMimeType("text/plain")) {
                    result.append(bodyPart.getContent().toString());
                }
            }
            return result.toString();
        }
        return "";
    }
}
