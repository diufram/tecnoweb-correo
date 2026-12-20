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
    private static final int MAXIMO_DE_TOKENS = 1000;
    private static final int MAXIMO_DE_INTENTOS = 2;
    private static final Duration ESPERA_ENTRE_INTENTOS = Duration.ofSeconds(1);
    private static final Duration ESPERA_MAXIMA = Duration.ofSeconds(4);
    private static final int CODIGO_LIMITE_DE_USO = 429;
    private static final int CODIGO_ERROR_DEL_SERVIDOR = 500;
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
        HttpRequest solicitud = armarSolicitud(instrucciones, mensajes);
        for (int intento = 1; intento <= MAXIMO_DE_INTENTOS; intento++) {
            boolean hayOtroIntento = intento < MAXIMO_DE_INTENTOS;
            try {
                HttpResponse<String> respuesta = http.send(solicitud, HttpResponse.BodyHandlers.ofString());
                int codigo = respuesta.statusCode();
                if (codigo < PRIMER_CODIGO_DE_ERROR) {
                    return extraerRespuesta(respuesta.body());
                }
                if (esTransitorio(codigo) && hayOtroIntento) {
                    logger.advertir("Groq respondió con HTTP " + codigo + "; se reintenta");
                    esperar(esperaIndicadaPor(respuesta));
                    continue;
                }
                logger.error("Groq respondió con HTTP " + codigo);
                return Optional.empty();
            } catch (IOException ex) {
                if (hayOtroIntento) {
                    logger.advertir("Falló la consulta a Groq (" + ex.getMessage() + "); se reintenta");
                    esperar(ESPERA_ENTRE_INTENTOS);
                    continue;
                }
                logger.error("Falló la consulta a Groq: " + ex.getMessage());
                return Optional.empty();
            } catch (JSONException ex) {
                logger.error("Groq devolvió una respuesta inválida: " + ex.getMessage());
                return Optional.empty();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                logger.error("Se interrumpió la consulta a Groq");
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** 429 (límite de uso) y 5xx (falla del servicio) suelen resolverse solos en segundos. */
    private static boolean esTransitorio(int codigo) {
        return codigo == CODIGO_LIMITE_DE_USO || codigo >= CODIGO_ERROR_DEL_SERVIDOR;
    }

    /** Usa Retry-After si viene, con un tope: mientras se espera, el sistema no lee el buzón. */
    private static Duration esperaIndicadaPor(HttpResponse<String> respuesta) {
        return respuesta.headers().firstValue("retry-after").map(valor -> {
            try {
                Duration indicada = Duration.ofMillis((long) (Double.parseDouble(valor.trim()) * 1000));
                return indicada.compareTo(ESPERA_MAXIMA) > 0 ? ESPERA_MAXIMA : indicada;
            } catch (NumberFormatException ex) {
                return ESPERA_ENTRE_INTENTOS;
            }
        }).orElse(ESPERA_ENTRE_INTENTOS);
    }

    /** Si lo interrumpen, deja la marca puesta: el siguiente envío lanza InterruptedException y se corta. */
    private static void esperar(Duration espera) {
        try {
            Thread.sleep(espera.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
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
        JSONObject cuerpo = new JSONObject()
                .put("model", configuracion.modelo())
                .put("temperature", TEMPERATURA)
                .put("max_completion_tokens", MAXIMO_DE_TOKENS)
                .put("messages", conversacion);
        if (configuracion.modelo().contains("gpt-oss")) {
            // Los modelos con razonamiento gastan tokens pensando: con poco razonamiento queda espacio para la respuesta.
            cuerpo.put("reasoning_effort", "low");
        }
        return cuerpo.toString();
    }

    private static JSONObject mensaje(String rol, String contenido) {
        return new JSONObject().put("role", rol).put("content", contenido);
    }
}
