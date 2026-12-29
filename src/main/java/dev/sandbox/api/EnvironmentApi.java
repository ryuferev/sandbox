package dev.sandbox.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import dev.sandbox.service.EnvironmentService;

import java.io.IOException;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

public final class EnvironmentApi implements HttpHandler {
    public static final String PATH = "/environments";
    private final EnvironmentService service;

    public EnvironmentApi(EnvironmentService service) {
        this.service = service;
    }

    private static final int MAX_REQUEST_BYTES = 4096;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                route(exchange);
            } catch (JsonProcessingException e) {
                Json.send(exchange, 400, Map.of("error", "Invalid request body"));
            } catch (IllegalArgumentException e) {
                Json.send(exchange, 400, Map.of("error", "Invalid name, lease or environment ID"));
            } catch (NoSuchElementException e) {
                Json.send(exchange, 404, Map.of("error", "Unknown environment"));
            }
        }
    }

    private void route(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        if (path.equals(PATH)) {
            if (!method.equals("POST")) {
                Json.methodNotAllowed(exchange, "POST");
                return;
            }
            create(exchange);
        } else if (path.startsWith(PATH + "/")) {
            String rawId = path.substring(PATH.length() + 1);
            UUID id = UUID.fromString(rawId);
            if (!id.toString().equalsIgnoreCase(rawId)) {
                throw new IllegalArgumentException("Invalid UUID");
            }
            if (method.equals("GET")) {
                Json.send(exchange, 200, service.get(id));
            } else if (method.equals("DELETE")) {
                service.delete(id);
                exchange.sendResponseHeaders(204, -1);
            } else {
                Json.methodNotAllowed(exchange, "GET, DELETE");
            }
        } else {
            Json.send(exchange, 404, Map.of("error", "Unknown route"));
        }
    }

    private void create(HttpExchange exchange) throws IOException {
        String type = exchange.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.split(";", 2)[0].trim().equalsIgnoreCase("application/json")) {
            Json.send(exchange, 415, Map.of("error", "Expected application/json"));
            return;
        }
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (bytes.length > MAX_REQUEST_BYTES) {
            Json.send(exchange, 413, Map.of("error", "Maximum body size is 4096 bytes"));
            return;
        }
        var body = Json.MAPPER.readTree(bytes);
        if (body == null || !body.isObject() || !body.path("name").isTextual()) {
            Json.send(exchange, 400, Map.of("error", "Expected an object with a name"));
            return;
        }
        var ttl = body.path("ttlMinutes");
        if (!ttl.isMissingNode() && !ttl.isInt()) {
            Json.send(exchange, 400, Map.of("error", "ttlMinutes must be an integer"));
            return;
        }
        int fields = ttl.isMissingNode() ? 1 : 2;
        if (body.size() != fields) {
            Json.send(exchange, 400, Map.of("error", "Unknown request field"));
            return;
        }
        var environment = service.create(body.get("name").textValue(), ttl.asInt(60));
        exchange.getResponseHeaders().set("Location", PATH + "/" + environment.id());
        Json.send(exchange, 202, environment);
    }
}
