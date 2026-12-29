package dev.sandbox.service;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Provider;
import dev.sandbox.repository.EnvironmentStore;
import dev.sandbox.worker.ProvisioningWorker;

import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Executor;

public final class EnvironmentService {
    private final EnvironmentStore store;
    private final Provider provider;
    private final Clock clock;
    private final ProvisioningWorker worker;
    private final Executor executor;

    public EnvironmentService(EnvironmentStore store, Provider provider, Clock clock,
                              ProvisioningWorker worker, Executor executor) {
        this.store = store;
        this.provider = provider;
        this.clock = clock;
        this.worker = worker;
        this.executor = executor;
    }

    public Environment create(String name, int ttlMinutes) {
        if (name == null || !name.matches("[a-z][a-z0-9-]{0,39}")) {
            throw new IllegalArgumentException("Expected a short lowercase environment name");
        }
        if (ttlMinutes < 1 || ttlMinutes > 1440) {
            throw new IllegalArgumentException("Expected a lease between 1 and 1440 minutes");
        }
        var now = clock.instant();
        var environment = Environment.requested(name, now, now.plus(Duration.ofMinutes(ttlMinutes)));
        store.insert(environment);
        executor.execute(() -> worker.provision(environment.id()));
        return environment;
    }

    public Environment get(UUID id) {
        return store.get(id);
    }

    public void delete(UUID id) {
        store.delete(id).ifPresent(provider::release);
    }

    public void expireDue() {
        store.expireDue(clock.instant()).forEach(provider::release);
    }
}
