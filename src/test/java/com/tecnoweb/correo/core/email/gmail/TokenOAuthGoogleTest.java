package com.tecnoweb.correo.core.email.gmail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TokenOAuthGoogleTest {
    private HttpServer servidor;
    private final List<String> solicitudes = new CopyOnWriteArrayList<>();
    private volatile int estado = 200;
    private volatile String respuesta = "{\"access_token\":\"token-1\",\"expires_in\":3600}";
    private Instant ahora = Instant.parse("2026-12-19T10:00:00Z");
    private final Clock reloj = new Clock() {
        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    };

    @BeforeEach
    void iniciarServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/token", intercambio -> {
            solicitudes.add(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(estado, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
    }

    @AfterEach
    void detenerServidor() {
        servidor.stop(0);
    }

    @Test
    void pideElTokenConElRefreshTokenYLosDatosDelCliente() throws IOException {
        String token = generador().tokenDeAcceso();

        assertEquals("token-1", token);
        assertEquals(1, solicitudes.size());
        assertTrue(solicitudes.get(0).contains("grant_type=refresh_token"));
        assertTrue(solicitudes.get(0).contains("client_id=id+cliente"));
        assertTrue(solicitudes.get(0).contains("client_secret=secreto%26raro"));
        assertTrue(solicitudes.get(0).contains("refresh_token=refresco"));
    }

    @Test
    void reutilizaElTokenMientrasNoEsteCercaDeVencer() throws IOException {
        TokenOAuthGoogle generador = generador();

        generador.tokenDeAcceso();
        ahora = ahora.plusSeconds(3000);
        generador.tokenDeAcceso();

        assertEquals(1, solicitudes.size());
    }

    @Test
    void renuevaElTokenUnMinutoAntesDeQueVenza() throws IOException {
        TokenOAuthGoogle generador = generador();
        generador.tokenDeAcceso();
        respuesta = "{\"access_token\":\"token-2\",\"expires_in\":3600}";

        ahora = ahora.plusSeconds(3600 - 59);
        String renovado = generador.tokenDeAcceso();

        assertEquals("token-2", renovado);
        assertEquals(2, solicitudes.size());
    }

    @Test
    void informaElMotivoCuandoGoogleRechazaLaRenovacionSinFiltrarSecretos() {
        estado = 400;
        respuesta = "{\"error\":\"invalid_grant\",\"error_description\":\"Token has been expired or revoked.\"}";

        IOException error = assertThrows(IOException.class, () -> generador().tokenDeAcceso());

        assertTrue(error.getMessage().contains("HTTP 400"));
        assertTrue(error.getMessage().contains("invalid_grant"));
        assertTrue(!error.getMessage().contains("secreto"));
        assertTrue(!error.getMessage().contains("refresco"));
    }

    @Test
    void rechazaUnaRespuestaSinElFormatoEsperado() {
        respuesta = "{\"otra_cosa\":1}";

        assertThrows(IOException.class, () -> generador().tokenDeAcceso());
    }

    private TokenOAuthGoogle generador() {
        ConfiguracionGmail configuracion = new ConfiguracionGmail("mesa@gmail.com", "id cliente", "secreto&raro",
                "refresco", "http://localhost:" + servidor.getAddress().getPort() + "/token",
                "imap.gmail.com", 993, "smtp.gmail.com", 587);
        return new TokenOAuthGoogle(configuracion, HttpClient.newHttpClient(), reloj);
    }
}
