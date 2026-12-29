package dev.sandbox;

import com.sun.net.httpserver.HttpServer;
import dev.sandbox.api.EnvironmentApi;
import dev.sandbox.api.Json;
import dev.sandbox.repository.EnvironmentStore;
import dev.sandbox.service.EnvironmentService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.Executors;

public final class Sandbox {
    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        var server = server(port);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("Sandbox listening at http://127.0.0.1:" + server.getAddress().getPort());
    }

    static HttpServer server(int port) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/health", exchange -> {
            try (exchange) {
                Json.send(exchange, 200, Map.of("status", "ok"));
            }
        });
        var service = new EnvironmentService(new EnvironmentStore(), Clock.systemUTC());
        server.createContext(EnvironmentApi.PATH, new EnvironmentApi(service));
        return server;
    }
}
