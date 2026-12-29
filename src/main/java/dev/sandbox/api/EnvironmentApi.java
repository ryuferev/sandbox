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

    private record CreateRequest(String name, Integer ttlMinutes) {}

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
                methodNotAllowed(exchange, "POST");
                return;
            }
            CreateRequest request = Json.MAPPER.readValue(exchange.getRequestBody(), CreateRequest.class);
            if (request == null) {
                throw new IllegalArgumentException("Missing request");
            }
            int ttl = request.ttlMinutes() == null ? 60 : request.ttlMinutes();
            var environment = service.create(request.name(), ttl);
            exchange.getResponseHeaders().set("Location", PATH + "/" + environment.id());
            Json.send(exchange, 202, environment);
        } else if (path.startsWith(PATH + "/")) {
            UUID id = UUID.fromString(path.substring(PATH.length() + 1));
            if (method.equals("GET")) {
                Json.send(exchange, 200, service.get(id));
            } else if (method.equals("DELETE")) {
                service.delete(id);
                exchange.sendResponseHeaders(204, -1);
            } else {
                methodNotAllowed(exchange, "GET, DELETE");
            }
        } else {
            Json.send(exchange, 404, Map.of("error", "Unknown route"));
        }
    }

    private void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        Json.send(exchange, 405, Map.of("error", "Method not allowed"));
    }
}
