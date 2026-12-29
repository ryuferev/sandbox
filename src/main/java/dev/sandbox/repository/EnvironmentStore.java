package dev.sandbox.repository;

import dev.sandbox.model.Environment;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

public final class EnvironmentStore {
    private final Map<UUID, Environment> environments = new HashMap<>();

    public synchronized void insert(Environment environment) {
        if (environments.putIfAbsent(environment.id(), environment) != null) {
            throw new IllegalStateException("Duplicate environment ID");
        }
    }

    public synchronized Environment get(UUID id) {
        Environment environment = environments.get(id);
        if (environment == null) {
            throw new NoSuchElementException("Unknown environment");
        }
        return environment;
    }
}
