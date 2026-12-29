package dev.sandbox.repository;

import dev.sandbox.model.Environment;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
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

    public synchronized Map<Environment.Status, Integer> statusCounts() {
        var counts = new EnumMap<Environment.Status, Integer>(Environment.Status.class);
        for (var status : Environment.Status.values()) {
            counts.put(status, 0);
        }
        for (var environment : environments.values()) {
            counts.merge(environment.status(), 1, Integer::sum);
        }
        return counts;
    }

    public synchronized boolean markReady(UUID id, UUID token) {
        Environment current = get(id);
        if (current.status() != Environment.Status.PROVISIONING) {
            return false;
        }
        environments.put(id, current.ready(token));
        return true;
    }

    public synchronized void markFailed(UUID id, String reason) {
        Environment current = get(id);
        if (current.status() == Environment.Status.PROVISIONING) {
            environments.put(id, current.failed(reason));
        }
    }

    /** Transfer ownership of any published allocation to the caller for cleanup. */
    public synchronized Optional<UUID> delete(UUID id) {
        Environment current = get(id);
        if (current.status() == Environment.Status.DELETED || current.status() == Environment.Status.EXPIRED) {
            return Optional.empty();
        }
        environments.put(id, current.deleted());
        return Optional.ofNullable(current.allocationToken());
    }

    public synchronized List<UUID> expireDue(Instant now) {
        var released = new ArrayList<UUID>();
        environments.replaceAll((id, current) -> {
            if (!current.dueAt(now)) {
                return current;
            }
            if (current.allocationToken() != null) {
                released.add(current.allocationToken());
            }
            return current.expired();
        });
        return released;
    }
}
