package dev.sandbox.worker;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.SimulatedProvider;
import dev.sandbox.repository.EnvironmentStore;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static dev.sandbox.model.Environment.Status.FAILED;
import static dev.sandbox.model.Environment.Status.READY;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ProvisioningWorkerTest {
    private final EnvironmentStore store = new EnvironmentStore();
    private final SimulatedProvider provider = new SimulatedProvider(2);
    private final ProvisioningWorker worker = new ProvisioningWorker(store, provider);

    @Test
    void recordsSuccessAndSkipsCompletedWork() {
        var environment = Environment.requested("preview", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);
        worker.provision(environment.id());
        worker.provision(environment.id());
        assertEquals(READY, store.get(environment.id()).status());
        assertEquals(1, provider.activeCount());
    }

    @Test
    void recordsTheProviderReasonOnFailure() {
        var environment = Environment.requested("system-reserved", Instant.EPOCH, Instant.EPOCH.plusSeconds(60));
        store.insert(environment);
        worker.provision(environment.id());
        var current = store.get(environment.id());
        assertEquals(FAILED, current.status());
        assertEquals("REJECTED", current.failure());
        assertEquals(0, provider.activeCount());
    }
}
