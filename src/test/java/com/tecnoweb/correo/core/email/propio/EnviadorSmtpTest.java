package com.tecnoweb.correo.core.email.propio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.mail.Message;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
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
    void enviaElDialogoSmtpCompletoYElMensajeArmadoConJavaMail() throws Exception {
        servidor = new ServidorSmtpFalso(null);

        ResultadoEnvio resultado = enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "Técnico Registrado",
                "<p>Hola ñandú</p>");

        assertTrue(resultado.esExitoso());
        assertEquals(List.of("HELO localhost", "MAIL FROM:<mesa@tecnoweb.org.bo>", "RCPT TO:<ana@correo.com>", "DATA"),
                servidor.comandos());
        MimeMessage recibido = servidor.mensajeMime();
        assertEquals("mesa@tecnoweb.org.bo", recibido.getFrom()[0].toString());
        assertEquals("ana@correo.com", recibido.getRecipients(Message.RecipientType.TO)[0].toString());
        assertEquals("Técnico Registrado", recibido.getSubject());
        assertTrue(recibido.getContentType().startsWith("text/html"));
        assertEquals("<p>Hola ñandú</p>", recibido.getContent());
        assertNotNull(recibido.getSentDate());
        assertNotNull(recibido.getMessageID());
    }

    @Test
    void elAsuntoConTildesViajaCodificadoYSoloConAscii() throws IOException {
        servidor = new ServidorSmtpFalso(null);

        enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "Técnico Registrado", "x");

        assertTrue(servidor.mensaje().contains("Subject: =?UTF-8?"));
        assertTrue(servidor.mensaje().chars().allMatch(caracter -> caracter < 128));
    }

    @Test
    void unaLineaQueEmpiezaConPuntoNoCortaElMensaje() throws Exception {
        servidor = new ServidorSmtpFalso(null);

        ResultadoEnvio resultado = enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "x", ".\n.oculto\nfin");

        assertTrue(resultado.esExitoso());
        assertEquals(".\n.oculto\nfin", ((String) servidor.mensajeMime().getContent()).replace("\r\n", "\n"));
    }

    @Test
    void aceptaUnSaludoDeVariasLineas() throws IOException {
        servidor = new ServidorSmtpFalso(null, List.of("220-servidor de la materia", "220 listo"));

        assertTrue(enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "x", "y").esExitoso());
    }

    @Test
    void cualquierRespuesta5xxEsUnErrorPermanente() throws IOException {
        servidor = new ServidorSmtpFalso("554 transacción fallida");

        assertTrue(enviadorHacia(servidor.puerto()).enviar("ana@correo.com", "x", "y").esErrorPermanente());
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

    private static class ServidorSmtpFalso implements AutoCloseable {
        private final ServerSocket socketServidor = new ServerSocket(0);
        private final List<String> comandos = new CopyOnWriteArrayList<>();
        private final String respuestaARcpt;
        private final List<String> saludo;
        private volatile String mensaje = "";
        private final Thread hilo;

        ServidorSmtpFalso(String respuestaARcpt) throws IOException {
            this(respuestaARcpt, List.of("220 listo"));
        }

        ServidorSmtpFalso(String respuestaARcpt, List<String> saludo) throws IOException {
            this.respuestaARcpt = respuestaARcpt;
            this.saludo = saludo;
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
            esperarMensaje();
            return mensaje;
        }

        MimeMessage mensajeMime() throws Exception {
            return new MimeMessage(Session.getInstance(new Properties()),
                    new ByteArrayInputStream(mensaje().getBytes(StandardCharsets.UTF_8)));
        }

        private void esperarMensaje() {
            try {
                hilo.join(5000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }

        private void atender() {
            try (Socket cliente = socketServidor.accept();
                    BufferedReader lector = new BufferedReader(
                            new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8));
                    Writer escritor = new OutputStreamWriter(cliente.getOutputStream(), StandardCharsets.UTF_8)) {
                for (String linea : saludo) {
                    responder(escritor, linea);
                }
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
                if (!texto.isEmpty()) {
                    texto.append("\r\n");
                }
                texto.append(linea.startsWith("..") ? linea.substring(1) : linea);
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
