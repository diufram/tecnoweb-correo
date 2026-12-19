package com.tecnoweb.correo.core.email.propio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EnviadorSmtpTest {
    private final Logger logger = new Logger("SMTP", List.of());
    private ServidorSmtpFalso servidor;

    @AfterEach
    void detenerServidor() throws IOException {
        if (servidor != null) {
            servidor.close();
        }
    }

    @Test
    void enviaElDialogoSmtpCompletoYElCuerpoCodificadoEnBase64() throws IOException {
        servidor = new ServidorSmtpFalso(null);

        ResultadoEnvio resultado = enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "Asunto de prueba", "<p>Hola ñandú</p>");

        assertTrue(resultado.esExitoso());
        assertEquals(List.of("HELO localhost", "MAIL FROM:<mesa@tecnoweb.org.bo>", "RCPT TO:<ana@correo.com>", "DATA"),
                servidor.comandos());
        assertTrue(servidor.mensaje().contains("From: <mesa@tecnoweb.org.bo>"));
        assertTrue(servidor.mensaje().contains("To: <ana@correo.com>"));
        assertTrue(servidor.mensaje().contains("Subject: Asunto de prueba"));
        assertEquals("<p>Hola ñandú</p>", cuerpoDecodificado(servidor.mensaje()));
    }

    @Test
    void unDestinatarioRechazadoEsUnErrorPermanente() throws IOException {
        servidor = new ServidorSmtpFalso("550 buzón inexistente");

        ResultadoEnvio resultado = enviadorHacia(servidor.puerto()).enviar("nadie@correo.com", "x", "y");

        assertTrue(resultado.esErrorPermanente());
        assertTrue(resultado.mensajeError().contains("550"));
    }

    @Test
    void unaRespuesta4xxEsUnErrorTransitorio() throws IOException {
        servidor = new ServidorSmtpFalso("450 intenta más tarde");

        ResultadoEnvio resultado = enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "x", "y");

        assertFalse(resultado.esExitoso());
        assertFalse(resultado.esErrorPermanente());
    }

    @Test
    void unServidorInaccesibleEsUnErrorTransitorio() throws IOException {
        int puertoCerrado;
        try (ServerSocket reservado = new ServerSocket(0)) {
            puertoCerrado = reservado.getLocalPort();
        }

        ResultadoEnvio resultado = enviadorHacia(puertoCerrado).enviar("ana@correo.com", "x", "y");

        assertEquals(ResultadoEnvio.Estado.ERROR_TRANSITORIO, resultado.estado());
    }

    private EnviadorSmtp enviadorHacia(int puerto) {
        return new EnviadorSmtp(new ConfiguracionServidorPropio("localhost", "mesa@tecnoweb.org.bo", "usuario",
                "clave", 110, puerto), logger);
    }

    private String cuerpoDecodificado(String mensaje) {
        String base64 = mensaje.substring(mensaje.indexOf("\r\n\r\n") + 4).replaceAll("\\s", "");
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    private static class ServidorSmtpFalso implements AutoCloseable {
        private final ServerSocket socketServidor = new ServerSocket(0);
        private final List<String> comandos = new CopyOnWriteArrayList<>();
        private final String respuestaARcpt;
        private volatile String mensaje = "";
        private final Thread hilo;

        ServidorSmtpFalso(String respuestaARcpt) throws IOException {
            this.respuestaARcpt = respuestaARcpt;
            this.hilo = new Thread(this::atender);
            hilo.setDaemon(true);
            hilo.start();
        }

        int puerto() {
            return socketServidor.getLocalPort();
        }

        List<String> comandos() {
            return new ArrayList<>(comandos);
        }

        String mensaje() {
            return mensaje;
        }

        private void atender() {
            try (Socket cliente = socketServidor.accept();
                    BufferedReader lector = new BufferedReader(
                            new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8));
                    Writer escritor = new OutputStreamWriter(cliente.getOutputStream(), StandardCharsets.UTF_8)) {
                responder(escritor, "220 listo");
                String linea;
                while ((linea = lector.readLine()) != null) {
                    if (linea.equals("QUIT")) {
                        responder(escritor, "221 adiós");
                        return;
                    }
                    comandos.add(linea);
                    if (linea.equals("DATA")) {
                        responder(escritor, "354 envía");
                        mensaje = leerMensaje(lector);
                        responder(escritor, "250 recibido");
                    } else if (linea.startsWith("RCPT TO") && respuestaARcpt != null) {
                        responder(escritor, respuestaARcpt);
                    } else {
                        responder(escritor, "250 ok");
                    }
                }
            } catch (IOException ignorada) {
                comandos.add("ERROR_DE_SERVIDOR");
            }
        }

        private String leerMensaje(BufferedReader lector) throws IOException {
            StringBuilder texto = new StringBuilder();
            String linea;
            while ((linea = lector.readLine()) != null && !linea.equals(".")) {
                texto.append(linea).append("\r\n");
            }
            return texto.toString();
        }

        private void responder(Writer escritor, String linea) throws IOException {
            escritor.write(linea + "\r\n");
            escritor.flush();
        }

        @Override
        public void close() throws IOException {
            socketServidor.close();
        }
    }
}
