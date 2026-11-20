package com.tecnoweb.correo.shared.infra.llm;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * {@link AsistenteLlm} backed by the Groq chat completions API (OpenAI compatible).
 * Needs {@code GROQ_API_KEY}; {@code GROQ_MODEL} is optional.
 */
public class GroqClient implements AsistenteLlm {

    private static final String LOG_SOURCE = "GROQ";
    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "openai/gpt-oss-20b";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json");
    private static final double TEMPERATURE = 0.5;
    private static final int MAX_COMPLETION_TOKENS = 300;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final OkHttpClient httpClient;
    private final String apiKey;
    private final String model;

    public GroqClient() {
        this(
                new OkHttpClient.Builder().callTimeout(TIMEOUT).build(),
                readSetting("GROQ_API_KEY"),
                Optional.ofNullable(readSetting("GROQ_MODEL")).orElse(DEFAULT_MODEL));
    }

    GroqClient(OkHttpClient httpClient, String apiKey, String model) {
        this.httpClient = httpClient;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public Optional<String> responder(String instrucciones, List<MensajeChat> mensajes) {
        if (apiKey == null) {
            AppLogger.warning(LOG_SOURCE, "GROQ_API_KEY is not configured; the LLM is disabled");
            return Optional.empty();
        }
        Request request = new Request.Builder()
                .url(ENDPOINT)
                .header("Authorization", "Bearer " + apiKey)
                .post(RequestBody.create(buildBody(instrucciones, mensajes), JSON_MEDIA_TYPE))
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                AppLogger.error(LOG_SOURCE, "Groq request failed with HTTP " + response.code());
                return Optional.empty();
            }
            return extraerRespuesta(response.body().string());
        } catch (IOException | JSONException ex) {
            AppLogger.error(LOG_SOURCE, "Groq request failed: " + ex.getMessage());
            return Optional.empty();
        }
    }

    private String buildBody(String instrucciones, List<MensajeChat> mensajes) {
        JSONArray messages = new JSONArray().put(message("system", instrucciones));
        mensajes.forEach(mensaje -> messages.put(message(mensaje.rol(), mensaje.contenido())));
        return new JSONObject()
                .put("model", model)
                .put("temperature", TEMPERATURE)
                .put("max_completion_tokens", MAX_COMPLETION_TOKENS)
                .put("messages", messages)
                .toString();
    }

    private static JSONObject message(String role, String content) {
        return new JSONObject().put("role", role).put("content", content);
    }

    static Optional<String> extraerRespuesta(String json) {
        String content = new JSONObject(json)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .optString("content", "")
                .trim();
        return content.isEmpty() ? Optional.empty() : Optional.of(content);
    }

    private static String readSetting(String name) {
        String fromEnv = System.getenv(name);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        String fromDotenv = Dotenv.configure().ignoreIfMissing().load().get(name);
        return fromDotenv == null || fromDotenv.isBlank() ? null : fromDotenv.trim();
    }
}
