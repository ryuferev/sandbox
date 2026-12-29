package dev.sandbox.service;

import dev.sandbox.model.Environment;
import dev.sandbox.repository.EnvironmentStore;

import java.time.Clock;
import java.util.UUID;

public final class EnvironmentService {
    private final EnvironmentStore store;
    private final Clock clock;

    public EnvironmentService(EnvironmentStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public Environment create(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A name is required");
        }
        var environment = Environment.requested(name, clock.instant());
        store.insert(environment);
        return environment;
    }

    public Environment get(UUID id) {
        return store.get(id);
    }
}
