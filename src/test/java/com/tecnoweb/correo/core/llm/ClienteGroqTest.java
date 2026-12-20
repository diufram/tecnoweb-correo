package com.tecnoweb.correo.core.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import com.tecnoweb.correo.core.logging.Logger;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ClienteGroqTest {
    private final Logger logger = new Logger("TEST", List.of());
    private final AtomicReference<String> autorizacion = new AtomicReference<>();
    private final AtomicReference<String> cuerpoRecibido = new AtomicReference<>();
    private final List<HttpServer> servidores = new ArrayList<>();

    @AfterEach
    void detenerLosServidores() {
        servidores.forEach(servidor -> servidor.stop(0));
    }

    @Test
    void extraeLaRespuestaSinEspaciosSobrantes() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  Hola!  \"}}]}";

        assertEquals(Optional.of("Hola!"), ClienteGroq.extraerRespuesta(json));
    }

    @Test
    void unaRespuestaEnBlancoSeTrataComoVacia() {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"  \"}}]}";

        assertTrue(ClienteGroq.extraerRespuesta(json).isEmpty());
    }

    @Test
    void enviaLaConversacionConLaClaveYDevuelveLaRespuesta() throws IOException {
        URI endpoint = servidorQueResponde(200, "{\"choices\":[{\"message\":{\"content\":\"Reinicia el router\"}}]}");
        ClienteGroq cliente = new ClienteGroq(new ConfiguracionGroq("gsk_clave", "modelo-x"), logger, endpoint);

        Optional<String> respuesta = cliente.responder("Eres un asistente",
                List.of(MensajeChat.deUsuario("No tengo internet"), MensajeChat.deAsistente("¿Y el router?")));

        assertEquals(Optional.of("Reinicia el router"), respuesta);
        assertEquals("Bearer gsk_clave", autorizacion.get());
        JSONObject cuerpo = new JSONObject(cuerpoRecibido.get());
        assertEquals("modelo-x", cuerpo.getString("model"));
        assertEquals("system", cuerpo.getJSONArray("messages").getJSONObject(0).getString("role"));
        assertEquals("Eres un asistente", cuerpo.getJSONArray("messages").getJSONObject(0).getString("content"));
        assertEquals("user", cuerpo.getJSONArray("messages").getJSONObject(1).getString("role"));
        assertEquals("assistant", cuerpo.getJSONArray("messages").getJSONObject(2).getString("role"));
    }

    @Test
    void unErrorHttpDevuelveVacioSinLanzarExcepcion() throws IOException {
        URI endpoint = servidorQueResponde(500, "{\"error\":\"caído\"}");
        ClienteGroq cliente = new ClienteGroq(new ConfiguracionGroq("gsk_clave", "modelo-x"), logger, endpoint);

        assertTrue(cliente.responder("instrucciones", List.of(MensajeChat.deUsuario("hola"))).isEmpty());
    }

    @Test
    void unaRespuestaMalFormadaDevuelveVacio() throws IOException {
        URI endpoint = servidorQueResponde(200, "no es json");
        ClienteGroq cliente = new ClienteGroq(new ConfiguracionGroq("gsk_clave", "modelo-x"), logger, endpoint);

        assertTrue(cliente.responder("instrucciones", List.of(MensajeChat.deUsuario("hola"))).isEmpty());
    }

    @Test
    void sinClaveNoLlamaALaRedYDevuelveVacio() throws IOException {
        URI endpoint = servidorQueResponde(200, "{}");
        ClienteGroq cliente = new ClienteGroq(new ConfiguracionGroq(null, "modelo-x"), logger, endpoint);

        assertTrue(cliente.responder("instrucciones", List.of(MensajeChat.deUsuario("hola"))).isEmpty());
        assertEquals(null, cuerpoRecibido.get());
    }

    private URI servidorQueResponde(int codigo, String cuerpo) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", intercambio -> {
            autorizacion.set(intercambio.getRequestHeaders().getFirst("Authorization"));
            cuerpoRecibido.set(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(codigo, bytes.length);
            intercambio.getResponseBody().write(bytes);
            intercambio.close();
        });
        servidor.start();
        servidores.add(servidor);
        return URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/");
    }
}
