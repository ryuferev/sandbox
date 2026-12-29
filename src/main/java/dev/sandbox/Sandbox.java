package dev.sandbox;

import com.sun.net.httpserver.HttpServer;
import dev.sandbox.api.EnvironmentApi;
import dev.sandbox.api.Json;
import dev.sandbox.provider.SimulatedProvider;
import dev.sandbox.repository.EnvironmentStore;
import dev.sandbox.service.EnvironmentService;
import dev.sandbox.worker.ProvisioningWorker;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class Sandbox implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService requests = Executors.newVirtualThreadPerTaskExecutor();
    private final ScheduledExecutorService workers = Executors.newScheduledThreadPool(4);
    private final ScheduledExecutorService cleanup = Executors.newSingleThreadScheduledExecutor();

    Sandbox(int port) throws IOException {
        var store = new EnvironmentStore();
        var provider = new SimulatedProvider(100);
        var worker = new ProvisioningWorker(store, provider,
                (task, delayMillis) -> workers.schedule(task, delayMillis, TimeUnit.MILLISECONDS));
        var service = new EnvironmentService(store, provider, Clock.systemUTC(), worker, workers);

        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(requests);
        server.createContext("/health", Json.get("/health", () -> Map.of("status", "ok")));
        server.createContext("/metrics", Json.get("/metrics", () -> Map.of(
                "environments", store.statusCounts(),
                "activeAllocations", provider.activeCount())));
        server.createContext(EnvironmentApi.PATH, new EnvironmentApi(service));
        cleanup.scheduleWithFixedDelay(service::expireDue, 10, 10, TimeUnit.SECONDS);
    }

    void start() {
        server.start();
    }

    int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
        requests.close();
        cleanup.close();
        workers.close();
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        var app = new Sandbox(port);
        Runtime.getRuntime().addShutdownHook(new Thread(app::close));
        app.start();
        System.out.println("Sandbox listening at http://127.0.0.1:" + app.port());
    }
}
