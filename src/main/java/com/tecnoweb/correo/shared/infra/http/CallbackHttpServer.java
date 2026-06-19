package com.tecnoweb.correo.shared.infra.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tecnoweb.correo.modules.pagos.PagoCallbackController;
import com.tecnoweb.correo.modules.pagos.PagoCallbackService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public class CallbackHttpServer {

    private static final String PATH_PAGOFACIL = "/callbacks/pagofacil";
    private final PagoCallbackController pagoCallbackController;
    private HttpServer server;
    private ExecutorService executor;

    public CallbackHttpServer() {
        this.pagoCallbackController = new PagoCallbackController();
    }

    public void start() {
        try {
            int port = callbackPort();
            server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
            server.createContext(PATH_PAGOFACIL, this::handlePagoFacil);
            executor = Executors.newFixedThreadPool(4);
            server.setExecutor(executor);
            server.start();
            AppLogger.success("HTTP", "Callback server activo en puerto " + port + " ruta " + PATH_PAGOFACIL);
        } catch (IOException e) {
            AppLogger.error("HTTP", "No se pudo iniciar callback server: " + e.getMessage());
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            if (executor != null) {
                executor.shutdown();
            }
            AppLogger.success("HTTP", "Callback server detenido");
        }
    }

    private void handlePagoFacil(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, false, "Metodo no permitido");
            return;
        }

        try {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            AppLogger.info("HTTP", "Callback PagoFacil recibido: " + body);
            PagoCallbackService.CallbackResult result = pagoCallbackController.procesar(body);
            sendJson(exchange, result.statusCode(), result.statusCode() >= 200 && result.statusCode() < 300, result.message());
        } catch (Exception e) {
            AppLogger.error("HTTP", "Error procesando callback PagoFacil: " + e.getMessage());
            sendJson(exchange, 500, false, "Error interno");
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, boolean ok, String message) throws IOException {
        JSONObject response = new JSONObject();
        response.put("ok", ok);
        response.put("message", message);
        byte[] bytes = response.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private int callbackPort() {
        String value = Dotenv.load().get("CALLBACK_PORT");
        if (value == null || value.isBlank()) {
            return 3000;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 3000;
        }
    }
}
