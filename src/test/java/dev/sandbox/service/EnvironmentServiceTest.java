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
    private final ProvisioningWorker worker = new ProvisioningWorker(store, provider,
            (task, delayMillis) -> tasks.add(task));
    private final EnvironmentService service = new EnvironmentService(store, provider, clock,
            worker, tasks::add);

    @Test
    void deletionReleasesOnlyThePublishedAllocation() {
        var environment = service.create("preview", 60);
        tasks.remove().run();
        assertEquals(1, provider.activeCount());
        service.delete(environment.id());
        service.delete(environment.id());
        assertEquals(0, provider.activeCount());
        assertTrue(store.delete(environment.id()).isEmpty());
    }

    @Test
    void deletionWinsAgainstPendingWorkAndLateCompletions() {
        var environment = service.create("preview", 60);
        service.delete(environment.id());
        tasks.remove().run();
        assertFalse(store.markReady(environment.id(), UUID.randomUUID()));
        store.markFailed(environment.id(), "UNAVAILABLE");
        assertEquals(Environment.Status.DELETED, service.get(environment.id()).status());
        assertEquals(0, provider.activeCount());
    }

    @Test
    void expirationIncludesTheDeadlineAndIsSafeToRepeat() {
        var live = service.create("live", 1);
        var queued = service.create("queued", 1);
        tasks.remove().run();
        assertTrue(store.expireDue(Instant.EPOCH.plusSeconds(59)).isEmpty());
        assertEquals(1, provider.activeCount());
        var later = new EnvironmentService(store, provider, Clock.offset(clock, java.time.Duration.ofMinutes(1)),
                worker, tasks::add);
        later.expireDue();
        later.expireDue();
        tasks.remove().run();
        service.delete(live.id());
        assertEquals(Environment.Status.EXPIRED, service.get(live.id()).status());
        assertEquals(Environment.Status.EXPIRED, service.get(queued.id()).status());
        assertEquals(0, provider.activeCount());
    }
}
