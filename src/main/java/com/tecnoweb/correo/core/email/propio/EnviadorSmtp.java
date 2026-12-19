package com.tecnoweb.correo.core.email.propio;

import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class EnviadorSmtp implements EnviadorDeCorreo {
    private static final int TIEMPO_ESPERA_MS = 10_000;
    private static final int LARGO_LINEA_BASE64 = 76;
    private static final String SALTO = "\r\n";

    private static class ErrorPermanenteSmtp extends IOException {
        ErrorPermanenteSmtp(String mensaje) {
            super(mensaje);
        }
    }

    private static class SesionSmtp implements AutoCloseable {
        private final Logger logger;
        private Socket socket;
        private BufferedReader lector;
        private DataOutputStream escritor;

        SesionSmtp(Logger logger) {
            this.logger = logger;
        }

        void conectar(String servidor, int puerto) throws IOException {
            if (servidor == null || servidor.isBlank()) {
                throw new UnknownHostException("MAIL_HOST no configurado");
            }
            socket = new Socket();
            socket.connect(new InetSocketAddress(servidor, puerto), TIEMPO_ESPERA_MS);
            socket.setSoTimeout(TIEMPO_ESPERA_MS);
            lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            escritor = new DataOutputStream(socket.getOutputStream());
            leerRespuesta();
        }

        void escribir(String comando) throws IOException {
            escritor.writeBytes(comando);
            leerRespuesta();
        }

        private void leerRespuesta() throws IOException {
            String respuesta = lector.readLine();
            if (respuesta == null) {
                throw new IOException("Conexion cerrada inesperadamente por el servidor SMTP");
            }
            if (respuesta.startsWith("550") || respuesta.startsWith("553") || respuesta.startsWith("501")) {
                throw new ErrorPermanenteSmtp("Destinatario rechazado: " + respuesta);
            }
            if (respuesta.startsWith("4") || respuesta.startsWith("5")) {
                throw new IOException("Respuesta de error del servidor SMTP: " + respuesta);
            }
        }

        @Override
        public void close() {
            try {
                if (escritor != null) {
                    despedirse();
                    escritor.close();
                }
                if (lector != null) {
                    lector.close();
                }
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException ex) {
                logger.advertir("Error al cerrar la conexión: " + ex.getMessage());
            }
        }

        private void despedirse() {
            try {
                escritor.writeBytes("QUIT" + SALTO);
                lector.readLine();
            } catch (IOException ex) {
                logger.advertir("No se pudo enviar QUIT: " + ex.getMessage());
            }
        }
    }

    private final ConfiguracionServidorPropio configuracion;
    private final Logger logger;

    public EnviadorSmtp(ConfiguracionServidorPropio configuracion, Logger logger) {
        this.configuracion = configuracion;
        this.logger = logger;
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml) {
        long inicio = System.currentTimeMillis();
        try (SesionSmtp sesion = new SesionSmtp(logger)) {
            sesion.conectar(configuracion.servidor(), configuracion.puertoSmtp());
            sesion.escribir("HELO " + configuracion.servidor() + SALTO);
            sesion.escribir("MAIL FROM:<" + configuracion.correo() + ">" + SALTO);
            sesion.escribir("RCPT TO:<" + destinatario + ">" + SALTO);
            sesion.escribir("DATA" + SALTO);
            sesion.escribir(armarMensaje(destinatario, asunto, cuerpoHtml));
            logger.informar("Correo enviado a " + destinatario + " en " + (System.currentTimeMillis() - inicio) + "ms");
            return ResultadoEnvio.exito();
        } catch (ErrorPermanenteSmtp ex) {
            logger.error("Error permanente al enviar correo a " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorPermanente(ex.getMessage());
        } catch (UnknownHostException ex) {
            String mensaje = "No se pudo conectar con el servidor: " + configuracion.servidor();
            logger.error(mensaje);
            return ResultadoEnvio.errorTransitorio(mensaje);
        } catch (IOException ex) {
            String mensaje = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            logger.error("Error al enviar correo a " + destinatario + ": " + mensaje);
            return ResultadoEnvio.errorTransitorio(mensaje);
        }
    }

    private String armarMensaje(String destinatario, String asunto, String cuerpoHtml) {
        return "From: <" + configuracion.correo().trim() + ">" + SALTO
                + "To: <" + destinatario.trim() + ">" + SALTO
                + "MIME-Version: 1.0" + SALTO
                + "Content-Type: text/html; charset=utf-8" + SALTO
                + "Content-Transfer-Encoding: base64" + SALTO
                + "Subject: " + asunto + SALTO
                + SALTO
                + codificarBase64Mime(cuerpoHtml.getBytes(StandardCharsets.UTF_8))
                + SALTO + "." + SALTO;
    }

    private String codificarBase64Mime(byte[] bytes) {
        return Base64.getMimeEncoder(LARGO_LINEA_BASE64, SALTO.getBytes(StandardCharsets.US_ASCII))
                .encodeToString(bytes);
    }
}
