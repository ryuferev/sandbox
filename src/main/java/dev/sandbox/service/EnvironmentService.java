package dev.sandbox.service;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Provider;
import dev.sandbox.repository.EnvironmentStore;
import dev.sandbox.worker.ProvisioningWorker;

import java.time.Clock;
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

    public Environment create(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A name is required");
        }
        var environment = Environment.requested(name, clock.instant());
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
}
