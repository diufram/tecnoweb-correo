package com.tecnoweb.correo.core.llm;

import com.tecnoweb.correo.core.logging.Logger;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ClienteGroq implements AsistenteLlm {
    private static final URI ENDPOINT = URI.create("https://api.groq.com/openai/v1/chat/completions");
    private static final double TEMPERATURA = 0.5;
    private static final int MAXIMO_DE_TOKENS = 300;
    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(10);
    private static final int PRIMER_CODIGO_DE_ERROR = 300;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIEMPO_ESPERA).build();
    private final ConfiguracionGroq configuracion;
    private final Logger logger;
    private final URI endpoint;

    public ClienteGroq(ConfiguracionGroq configuracion, Logger logger) {
        this(configuracion, logger, ENDPOINT);
    }

    ClienteGroq(ConfiguracionGroq configuracion, Logger logger, URI endpoint) {
        this.configuracion = configuracion;
        this.logger = logger;
        this.endpoint = endpoint;
    }

    @Override
    public Optional<String> responder(String instrucciones, List<MensajeChat> mensajes) {
        if (!configuracion.tieneApiKey()) {
            logger.advertir("GROQ_API_KEY no está configurada; el asistente está desactivado");
            return Optional.empty();
        }
        try {
            HttpResponse<String> respuesta = http.send(armarSolicitud(instrucciones, mensajes),
                    HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() >= PRIMER_CODIGO_DE_ERROR) {
                logger.error("Groq respondió con HTTP " + respuesta.statusCode());
                return Optional.empty();
            }
            return extraerRespuesta(respuesta.body());
        } catch (IOException | JSONException ex) {
            logger.error("Falló la consulta a Groq: " + ex.getMessage());
            return Optional.empty();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            logger.error("Se interrumpió la consulta a Groq");
            return Optional.empty();
        }
    }

    static Optional<String> extraerRespuesta(String json) {
        String contenido = new JSONObject(json)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .optString("content", "")
                .trim();
        return contenido.isEmpty() ? Optional.empty() : Optional.of(contenido);
    }

    private HttpRequest armarSolicitud(String instrucciones, List<MensajeChat> mensajes) {
        return HttpRequest.newBuilder(endpoint)
                .timeout(TIEMPO_ESPERA)
                .header("Authorization", "Bearer " + configuracion.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(armarCuerpo(instrucciones, mensajes)))
                .build();
    }

    private String armarCuerpo(String instrucciones, List<MensajeChat> mensajes) {
        JSONArray conversacion = new JSONArray().put(mensaje("system", instrucciones));
        mensajes.forEach(mensaje -> conversacion.put(mensaje(mensaje.rol(), mensaje.contenido())));
        return new JSONObject()
                .put("model", configuracion.modelo())
                .put("temperature", TEMPERATURA)
                .put("max_completion_tokens", MAXIMO_DE_TOKENS)
                .put("messages", conversacion)
                .toString();
    }

    private static JSONObject mensaje(String rol, String contenido) {
        return new JSONObject().put("role", rol).put("content", contenido);
    }
}
