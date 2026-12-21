package com.tecnoweb.correo.core.email.propio;

import com.tecnoweb.correo.core.email.ArmadorDeMensaje;
import com.tecnoweb.correo.core.email.CorreoSaliente;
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
import javax.mail.MessagingException;

public class EnviadorSmtp implements EnviadorDeCorreo {
    private static final String SALTO = "\r\n";

    private static class ErrorPermanenteSmtp extends IOException {
        ErrorPermanenteSmtp(String mensaje) {
            super(mensaje);
        }
    }

    private static class SesionSmtp implements AutoCloseable {
        private final Logger logger;
        private final int tiempoEsperaMs;
        private Socket socket;
        private BufferedReader lector;
        private DataOutputStream escritor;

        SesionSmtp(Logger logger, int tiempoEsperaMs) {
            this.logger = logger;
            this.tiempoEsperaMs = tiempoEsperaMs;
        }

        void conectar(String servidor, int puerto) throws IOException {
            if (servidor == null || servidor.isBlank()) {
                throw new UnknownHostException("MAIL_HOST no configurado");
            }
            socket = new Socket();
            socket.connect(new InetSocketAddress(servidor, puerto), tiempoEsperaMs);
            socket.setSoTimeout(tiempoEsperaMs);
            lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            escritor = new DataOutputStream(socket.getOutputStream());
            leerRespuesta();
        }

        void escribir(String comando) throws IOException {
            escritor.writeBytes(comando);
            leerRespuesta();
        }

        private void leerRespuesta() throws IOException {
            String respuesta = leerLineaFinal();
            if (respuesta.startsWith("5")) {
                throw new ErrorPermanenteSmtp("El servidor SMTP rechazó el envío: " + respuesta);
            }
            if (respuesta.startsWith("4")) {
                throw new IOException("Respuesta de error del servidor SMTP: " + respuesta);
            }
        }

        /** Una respuesta SMTP puede tener varias líneas ("250-..."); la última lleva un espacio ("250 ..."). */
        private String leerLineaFinal() throws IOException {
            while (true) {
                String linea = lector.readLine();
                if (linea == null) {
                    throw new IOException("Conexion cerrada inesperadamente por el servidor SMTP");
                }
                boolean continua = linea.length() > 3 && linea.charAt(3) == '-';
                if (!continua) {
                    return linea;
                }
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

    private final ArmadorDeMensaje armador = new ArmadorDeMensaje();
    private final ConfiguracionServidorPropio configuracion;
    private final Logger logger;

    public EnviadorSmtp(ConfiguracionServidorPropio configuracion, Logger logger) {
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
        long inicio = System.currentTimeMillis();
        String destinatario = correo.destinatario().trim();
        String datos;
        try {
            datos = armador.comoDatosSmtp(armador.armar(configuracion.correo().trim(), correo));
        } catch (MessagingException | IOException ex) {
            logger.error("No se pudo armar el correo para " + destinatario + ": " + ex.getMessage());
            return ResultadoEnvio.errorPermanente(ex.getMessage());
        }
        try (SesionSmtp sesion = new SesionSmtp(logger, configuracion.tiempoEsperaMs())) {
            sesion.conectar(configuracion.servidor(), configuracion.puertoSmtp());
            sesion.escribir("HELO " + configuracion.servidor() + SALTO);
            sesion.escribir("MAIL FROM:<" + configuracion.correo() + ">" + SALTO);
            sesion.escribir("RCPT TO:<" + destinatario + ">" + SALTO);
            sesion.escribir("DATA" + SALTO);
            sesion.escribir(datos);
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

}
