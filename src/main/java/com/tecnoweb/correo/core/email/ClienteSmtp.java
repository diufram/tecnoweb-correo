package com.tecnoweb.correo.core.email;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.tecnoweb.correo.core.logging.Bitacora;

public class ClienteSmtp {

    private static final int SMTP_TIMEOUT_MS = 10_000;

    public enum EstadoEntrega {
        SUCCESS,
        TRANSIENT_ERROR,
        PERMANENT_ERROR
    }

    public record ResultadoEntrega(EstadoEntrega estado, String mensajeError) {
        public static ResultadoEntrega exito() {
            return new ResultadoEntrega(EstadoEntrega.SUCCESS, null);
        }

        public static ResultadoEntrega errorTransitorio(String mensajeError) {
            return new ResultadoEntrega(EstadoEntrega.TRANSIENT_ERROR, mensajeError);
        }

        public static ResultadoEntrega errorPermanente(String mensajeError) {
            return new ResultadoEntrega(EstadoEntrega.PERMANENT_ERROR, mensajeError);
        }

        public boolean esExitoso() {
            return estado == EstadoEntrega.SUCCESS;
        }

        public boolean esErrorPermanente() {
            return estado == EstadoEntrega.PERMANENT_ERROR;
        }
    }

    private static class ErrorPermanenteSmtp extends IOException {
        ErrorPermanenteSmtp(String message) {
            super(message);
        }
    }

    private static class SesionSmtp implements AutoCloseable {
        private Socket socket;
        private BufferedReader reader;
        private DataOutputStream writer;

        void connect(String host, int port) throws IOException {
            if (host == null || host.isBlank()) {
                throw new UnknownHostException("MAIL_HOST no configurado");
            }
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), SMTP_TIMEOUT_MS);
            socket.setSoTimeout(SMTP_TIMEOUT_MS);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new DataOutputStream(socket.getOutputStream());
            leerRespuesta();
        }

        void escribirComando(String command) throws IOException {
            writer.writeBytes(command);
            leerRespuesta();
        }

        String leerRespuesta() throws IOException {
            String response = reader.readLine();
            if (response == null) {
                throw new IOException("Conexion cerrada inesperadamente por el servidor SMTP");
            }
            if (response.startsWith("550") || response.startsWith("553") || response.startsWith("501")) {
                throw new ErrorPermanenteSmtp("Destinatario rechazado: " + response);
            }
            if (response.startsWith("4") || response.startsWith("5")) {
                throw new IOException("Respuesta de error del servidor SMTP: " + response);
            }
            return response;
        }

        @Override
        public void close() {
            try {
                if (writer != null) {
                    try {
                        writer.writeBytes("QUIT\r\n");
                        if (reader != null) {
                            reader.readLine();
                        }
                    } catch (IOException e) {
                        Bitacora.advertir("SMTP", "No se pudo enviar QUIT: " + e.getMessage());
                    }
                    writer.close();
                }
                if (reader != null) {
                    reader.close();
                }
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                Bitacora.advertir("SMTP", "Error al cerrar conexion: " + e.getMessage());
            } finally {
                writer = null;
                reader = null;
                socket = null;
            }
        }
    }

    private final CredencialesCorreo credentials;

    public ClienteSmtp(CredencialesCorreo credentials) {
        this.credentials = credentials;
    }

    public ResultadoEntrega entregar(CorreoSaliente email) {
        if (email == null) {
            return ResultadoEntrega.errorPermanente("QueuedEmail nulo");
        }
        if (email.tieneImagenEnLinea()) {
            return entregarConImagenEnLinea(
                    email.getCorreoDestinatario(),
                    email.getAsunto(),
                    email.getCuerpoHtml(),
                    email.getImagenEnLineaBase64(),
                    email.getIdContenidoEnLinea());
        }
        return entregarNormalOEnHilo(
                email.getCorreoDestinatario(),
                email.getCorreosCopia(),
                email.getAsunto(),
                email.getCuerpoHtml(),
                email.getIdMensaje(),
                email.getIdMensajeRespondido());
    }

    public void enviarCorreo(String destinatario, String asunto, String cuerpo) {
        entregarNormalOEnHilo(destinatario, List.of(), asunto, cuerpo, null, null);
    }

    public boolean enviarCorreoConIdMensaje(String destinatario, String asunto, String cuerpo, String idMensaje) {
        return entregarNormalOEnHilo(destinatario, List.of(), asunto, cuerpo, idMensaje, null).esExitoso();
    }

    public boolean enviarCorreoConIdMensaje(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String idMensaje) {
        return entregarNormalOEnHilo(destinatario, ccDestinatarios, asunto, cuerpo, idMensaje, null).esExitoso();
    }

    public boolean enviarCorreoEnHilo(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String idMensaje,
            String inReplyToMessageId) {
        return entregarNormalOEnHilo(
                destinatario, ccDestinatarios, asunto, cuerpo, idMensaje, inReplyToMessageId).esExitoso();
    }

    public void enviarCorreoConImagen(
            String destinatario,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) {
        entregarConImagenEnLinea(destinatario, asunto, cuerpo, imageBase64, contentId);
    }

    private ResultadoEntrega entregarNormalOEnHilo(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String idMensaje,
            String inReplyToMessageId) {
        if (credentials == null) {
            return ResultadoEntrega.errorTransitorio("Credenciales SMTP no inicializadas");
        }
        long startedAt = System.currentTimeMillis();
        List<String> cleanCc = limpiarCorreosCopia(destinatario, ccDestinatarios);
        try (SesionSmtp session = new SesionSmtp()) {
            session.connect(credentials.getServidor(), credentials.getPuertoSmtp());
            session.escribirComando("HELO " + credentials.getServidor() + "\r\n");
            session.escribirComando("MAIL FROM:<" + credentials.getCorreo() + ">\r\n");
            session.escribirComando("RCPT TO:<" + destinatario + ">\r\n");
            for (String cc : cleanCc) {
                session.escribirComando("RCPT TO:<" + cc + ">\r\n");
            }
            enviarDatos(session, destinatario, cleanCc, asunto, cuerpo, idMensaje, inReplyToMessageId);
            String ccLog = cleanCc.isEmpty() ? "" : " (CC: " + String.join(", ", cleanCc) + ")";
            Bitacora.informar("SMTP", "Correo enviado a " + destinatario + ccLog + " en " + tiempoTranscurrido(startedAt) + "ms");
            return ResultadoEntrega.exito();
        } catch (ErrorPermanenteSmtp e) {
            Bitacora.error("SMTP", "Error permanente al enviar correo a " + destinatario + ": " + e.getMessage());
            return ResultadoEntrega.errorPermanente(e.getMessage());
        } catch (UnknownHostException e) {
            String msg = "No se pudo conectar con el servidor: " + credentials.getServidor();
            Bitacora.error("SMTP", msg);
            return ResultadoEntrega.errorTransitorio(msg);
        } catch (IOException e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            Bitacora.error("SMTP", "Error al enviar correo a " + destinatario + ": " + msg);
            return ResultadoEntrega.errorTransitorio(msg);
        }
    }

    private ResultadoEntrega entregarConImagenEnLinea(
            String destinatario,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) {
        if (credentials == null) {
            return ResultadoEntrega.errorTransitorio("Credenciales SMTP no inicializadas");
        }
        long startedAt = System.currentTimeMillis();
        try (SesionSmtp session = new SesionSmtp()) {
            session.connect(credentials.getServidor(), credentials.getPuertoSmtp());
            session.escribirComando("HELO " + credentials.getServidor() + "\r\n");
            session.escribirComando("MAIL FROM:<" + credentials.getCorreo() + ">\r\n");
            session.escribirComando("RCPT TO:<" + destinatario + ">\r\n");
            enviarDatosConImagen(session, asunto, cuerpo, imageBase64, contentId);
            Bitacora.informar("SMTP", "Correo con imagen enviado a " + destinatario + " en " + tiempoTranscurrido(startedAt) + "ms");
            return ResultadoEntrega.exito();
        } catch (ErrorPermanenteSmtp e) {
            Bitacora.error("SMTP", "Error permanente al enviar correo a " + destinatario + ": " + e.getMessage());
            return ResultadoEntrega.errorPermanente(e.getMessage());
        } catch (UnknownHostException e) {
            String msg = "No se pudo conectar con el servidor: " + credentials.getServidor();
            Bitacora.error("SMTP", msg);
            return ResultadoEntrega.errorTransitorio(msg);
        } catch (IOException e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            Bitacora.error("SMTP", "Error al enviar correo a " + destinatario + ": " + msg);
            return ResultadoEntrega.errorTransitorio(msg);
        }
    }

    private List<String> limpiarCorreosCopia(String primaryRecipient, List<String> rawCc) {
        if (rawCc == null || rawCc.isEmpty()) {
            return List.of();
        }
        String primaryNormalized = primaryRecipient == null ? "" : primaryRecipient.trim().toLowerCase();
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>();
        for (String email : rawCc) {
            if (email == null || email.isBlank()) {
                continue;
            }
            String trimmed = email.trim();
            String normalized = trimmed.toLowerCase();
            if (!normalized.equals(primaryNormalized) && seen.add(normalized)) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private void enviarDatos(
            SesionSmtp session,
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String idMensaje,
            String inReplyToMessageId) throws IOException {
        session.escribirComando("DATA\r\n");

        StringBuilder message = new StringBuilder();
        if (credentials != null && credentials.getCorreo() != null && !credentials.getCorreo().isBlank()) {
            message.append("From: <").append(credentials.getCorreo().trim()).append(">\r\n");
        }
        if (destinatario != null && !destinatario.isBlank()) {
            message.append("To: <").append(destinatario.trim()).append(">\r\n");
        }
        if (ccDestinatarios != null && !ccDestinatarios.isEmpty()) {
            String ccHeader = ccDestinatarios.stream()
                    .map(email -> "<" + email + ">")
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            if (!ccHeader.isBlank()) {
                message.append("Cc: ").append(ccHeader).append("\r\n");
            }
        }
        message.append("MIME-Version: 1.0\r\n");
        message.append("Content-Type: text/html; charset=utf-8\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        if (idMensaje != null && !idMensaje.isBlank()) {
            message.append("Message-ID: ").append(idMensaje.trim()).append("\r\n");
        }
        if (inReplyToMessageId != null && !inReplyToMessageId.isBlank()) {
            String cleanRef = inReplyToMessageId.trim();
            message.append("In-Reply-To: ").append(cleanRef).append("\r\n");
            message.append("References: ").append(cleanRef).append("\r\n");
        }
        message.append("Subject: ").append(asunto).append("\r\n");
        message.append("\r\n");
        message.append(codificarBase64Mime(cuerpo.getBytes(StandardCharsets.UTF_8)));
        message.append("\r\n.\r\n");

        session.escribirComando(message.toString());
    }

    private void enviarDatosConImagen(
            SesionSmtp session,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) throws IOException {
        session.escribirComando("DATA\r\n");

        String boundary = "----=_TecnoWebCorreo_" + System.currentTimeMillis();
        String cleanBase64 = imageBase64 == null ? "" : imageBase64.replaceAll("\\s", "");
        byte[] imageBytes = Base64.getDecoder().decode(cleanBase64);
        String encodedImage = codificarBase64Mime(imageBytes);

        StringBuilder message = new StringBuilder();
        message.append("MIME-Version: 1.0\r\n");
        message.append("Subject: ").append(asunto).append("\r\n");
        message.append("Content-Type: multipart/related; boundary=\"").append(boundary).append("\"\r\n");
        message.append("\r\n");

        message.append("--").append(boundary).append("\r\n");
        message.append("Content-Type: text/html; charset=utf-8\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        message.append("\r\n");
        message.append(codificarBase64Mime(cuerpo.getBytes(StandardCharsets.UTF_8))).append("\r\n");

        message.append("--").append(boundary).append("\r\n");
        message.append("Content-Type: image/png; name=\"qr.png\"\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        message.append("Content-ID: <").append(contentId).append(">\r\n");
        message.append("Content-Disposition: inline; filename=\"qr.png\"\r\n");
        message.append("\r\n");
        message.append(encodedImage).append("\r\n");
        message.append("--").append(boundary).append("--\r\n");
        message.append(".\r\n");

        session.escribirComando(message.toString());
    }

    private String codificarBase64Mime(byte[] bytes) {
        return Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(bytes);
    }

    private long tiempoTranscurrido(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }
}
