package dev.sandbox.worker;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Allocation;
import dev.sandbox.provider.SimulatedProvider;
import dev.sandbox.repository.EnvironmentStore;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import static dev.sandbox.model.Environment.Status.FAILED;
import static dev.sandbox.model.Environment.Status.PROVISIONING;
import static dev.sandbox.model.Environment.Status.READY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProvisioningWorkerTest {
    private final EnvironmentStore store = new EnvironmentStore();
    private final SimulatedProvider provider = new SimulatedProvider(2);
    private final ArrayDeque<Runnable> pending = new ArrayDeque<>();
    private final List<Long> delays = new ArrayList<>();
    private final ProvisioningWorker worker = new ProvisioningWorker(store, provider, (task, delay) -> {
        pending.add(task);
        delays.add(delay);
    });

    @Test
    void recordsSuccessAndSkipsCompletedWork() {
        var environment = Environment.requested("preview", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);
        worker.provision(environment.id());
        worker.provision(environment.id());
        assertEquals(READY, store.get(environment.id()).status());
        assertEquals(1, provider.activeCount());
        assertTrue(pending.isEmpty());
    }

    @Test
    void recordsTheProviderReasonOnFailure() {
        var environment = Environment.requested("system-reserved", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);
        worker.provision(environment.id());
        while (!pending.isEmpty()) {
            pending.remove().run();
        }
        var current = store.get(environment.id());
        assertEquals(FAILED, current.status());
        assertEquals("REJECTED", current.failure());
        assertEquals(0, provider.activeCount());
    }

    @Test
    void recoversWhenCapacityBecomesAvailable() throws Exception {
        var occupied = Allocation.request("other");
        provider.reserve(occupied);
        provider.reserve(Allocation.request("another"));
        var environment = Environment.requested("preview", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);

        worker.provision(environment.id());
        assertEquals(PROVISIONING, store.get(environment.id()).status());
        provider.release(occupied.token());
        pending.remove().run();

        assertEquals(READY, store.get(environment.id()).status());
        assertEquals(List.of(250L), delays);
        assertTrue(pending.isEmpty());
    }

    @Test
    void limitsAttemptsAndIncreasesTheDelay() throws Exception {
        provider.reserve(Allocation.request("other"));
        provider.reserve(Allocation.request("another"));
        var environment = Environment.requested("preview", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);

        worker.provision(environment.id());
        pending.remove().run();
        assertEquals(PROVISIONING, store.get(environment.id()).status());
        pending.remove().run();

        var result = store.get(environment.id());
        assertEquals(FAILED, result.status());
        assertEquals("UNAVAILABLE", result.failure());
        assertEquals(List.of(250L, 500L), delays);
        assertTrue(pending.isEmpty());
    }
}
