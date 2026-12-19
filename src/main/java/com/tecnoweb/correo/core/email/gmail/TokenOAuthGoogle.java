package com.tecnoweb.correo.core.email.gmail;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.json.JSONException;
import org.json.JSONObject;

public class TokenOAuthGoogle {
    private static final Duration MARGEN_DE_RENOVACION = Duration.ofMinutes(1);
    private static final Duration TIEMPO_ESPERA = Duration.ofSeconds(10);

    private final ConfiguracionGmail configuracion;
    private final HttpClient cliente;
    private final Clock reloj;
    private String tokenActual;
    private Instant expiracion = Instant.MIN;

    public TokenOAuthGoogle(ConfiguracionGmail configuracion, HttpClient cliente, Clock reloj) {
        this.configuracion = configuracion;
        this.cliente = cliente;
        this.reloj = reloj;
    }

    public synchronized String tokenDeAcceso() throws IOException {
        if (tokenActual == null || !reloj.instant().isBefore(expiracion.minus(MARGEN_DE_RENOVACION))) {
            renovar();
        }
        return tokenActual;
    }

    private void renovar() throws IOException {
        HttpResponse<String> respuesta = enviarSolicitud();
        if (respuesta.statusCode() != 200) {
            throw new IOException("Google rechazó la renovación del token (HTTP " + respuesta.statusCode() + "): "
                    + describirError(respuesta.body()));
        }
        try {
            JSONObject json = new JSONObject(respuesta.body());
            tokenActual = json.getString("access_token");
            expiracion = reloj.instant().plusSeconds(json.getLong("expires_in"));
        } catch (JSONException ex) {
            throw new IOException("La respuesta de Google no tiene el formato esperado", ex);
        }
    }

    private HttpResponse<String> enviarSolicitud() throws IOException {
        HttpRequest solicitud = HttpRequest.newBuilder(URI.create(configuracion.urlToken()))
                .timeout(TIEMPO_ESPERA)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(armarFormulario()))
                .build();
        try {
            return cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Se interrumpió la renovación del token", ex);
        }
    }

    private String armarFormulario() {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("grant_type", "refresh_token");
        campos.put("client_id", configuracion.clientId());
        campos.put("client_secret", configuracion.clientSecret());
        campos.put("refresh_token", configuracion.refreshToken());
        return campos.entrySet().stream()
                .map(campo -> codificar(campo.getKey()) + "=" + codificar(campo.getValue()))
                .collect(Collectors.joining("&"));
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private String describirError(String cuerpo) {
        try {
            JSONObject json = new JSONObject(cuerpo);
            return json.optString("error") + " " + json.optString("error_description");
        } catch (JSONException ex) {
            return "respuesta no interpretable";
        }
    }
}
