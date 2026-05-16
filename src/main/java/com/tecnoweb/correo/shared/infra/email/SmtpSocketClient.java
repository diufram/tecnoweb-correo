package com.tecnoweb.correo.shared.infra.email;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SmtpSocketClient {

    private static final Logger LOGGER = Logger.getLogger(SmtpSocketClient.class.getName());

    private final MailCredentials credentials;
    private Socket socket;
    private BufferedReader reader;
    private DataOutputStream writer;

    public SmtpSocketClient(MailCredentials credentials) {
        this.credentials = credentials;
    }

    public void sendEmail(String destinatario, String asunto, String cuerpo) {
        try {
            connect();
            sendHELO();
            sendMailFrom();
            sendRcptTo(destinatario);
            sendData(asunto, cuerpo);
            disconnect();
            LOGGER.info("Correo enviado con exito a: " + destinatario + " | asunto: " + asunto);
        } catch (UnknownHostException e) {
            LOGGER.log(Level.WARNING, "No se pudo conectar con el servidor: " + credentials.getMailHost(), e);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error de E/S al enviar correo a " + destinatario, e);
        }
    }

    private void connect() throws UnknownHostException, IOException {
        socket = new Socket(credentials.getMailHost(), credentials.getPortSmtp());
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new DataOutputStream(socket.getOutputStream());
        LOGGER.info("Conectado al servidor SMTP: " + credentials.getMailHost() + ":" + credentials.getPortSmtp());
        readResponse();
    }

    private void sendHELO() throws IOException {
        String command = "HELO " + credentials.getMailHost() + "\r\n";
        writer.writeBytes(command);
        LOGGER.info("EHLO enviado: " + credentials.getMailHost());
        readResponse();
    }

    private void sendMailFrom() throws IOException {
        String command = "MAIL FROM:<" + credentials.getMailEmail() + ">\r\n";
        writer.writeBytes(command);
        LOGGER.info("MAIL FROM enviado: " + credentials.getMailEmail());
        readResponse();
    }

    private void sendRcptTo(String destinatario) throws IOException {
        String command = "RCPT TO:<" + destinatario + ">\r\n";
        writer.writeBytes(command);
        LOGGER.info("RCPT TO enviado: " + destinatario);
        String response = readResponse();
        if (response != null && response.startsWith("550")) {
            throw new IOException("Destinatario rechazado: " + response);
        }
    }

    private void sendData(String asunto, String cuerpo) throws IOException {
        String command = "DATA\r\n";
        writer.writeBytes(command);
        readResponse();

        StringBuilder message = new StringBuilder();
        message.append("Content-Type: text/html; charset=utf-8\r\n");
        message.append("Subject: ").append(asunto).append("\r\n");
        message.append("\r\n");
        message.append(cuerpo);
        message.append("\r\n.\r\n");

        writer.writeBytes(message.toString());
        LOGGER.info("DATA enviado, asunto: " + asunto);
        readResponse();
    }

    private String readResponse() throws IOException {
        String response = reader.readLine();
        if (response != null) {
            LOGGER.info("SMTP Response: " + response);
            if (response.startsWith("550") || response.startsWith("553")) {
                throw new IOException("Destinatario rechazado: " + response);
            }
        }
        return response;
    }

    private void disconnect() {
        try {
            if (writer != null) {
                writer.writeBytes("QUIT\r\n");
                readResponse();
                writer.close();
            }
            if (reader != null) {
                reader.close();
            }
            if (socket != null) {
                socket.close();
            }
            LOGGER.info("Conexion SMTP cerrada");
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error al cerrar conexion SMTP", e);
        }
    }
}