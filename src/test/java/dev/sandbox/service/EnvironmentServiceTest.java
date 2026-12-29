package dev.sandbox.service;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.SimulatedProvider;
import dev.sandbox.repository.EnvironmentStore;
import dev.sandbox.worker.ProvisioningWorker;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvironmentServiceTest {
    private final EnvironmentStore store = new EnvironmentStore();
    private final SimulatedProvider provider = new SimulatedProvider(1);
    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
    private final ArrayDeque<Runnable> tasks = new ArrayDeque<>();
    private final EnvironmentService service = new EnvironmentService(store, provider, clock,
            new ProvisioningWorker(store, provider), tasks::add);

    @Test
    void deletionReleasesOnlyThePublishedAllocation() {
        var environment = service.create("preview");
        tasks.remove().run();
        assertEquals(1, provider.activeCount());
        service.delete(environment.id());
        service.delete(environment.id());
        assertEquals(0, provider.activeCount());
        assertTrue(store.delete(environment.id()).isEmpty());
    }

    @Test
    void deletionWinsAgainstPendingWorkAndLateCompletions() {
        var environment = service.create("preview");
        service.delete(environment.id());
        tasks.remove().run();
        assertFalse(store.markReady(environment.id(), UUID.randomUUID()));
        store.markFailed(environment.id(), "UNAVAILABLE");
        assertEquals(Environment.Status.DELETED, service.get(environment.id()).status());
        assertEquals(0, provider.activeCount());
    }
}
