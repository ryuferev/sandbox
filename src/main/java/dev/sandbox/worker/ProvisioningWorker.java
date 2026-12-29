package dev.sandbox.worker;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Allocation;
import dev.sandbox.provider.Provider;
import dev.sandbox.provider.ProviderException;
import dev.sandbox.repository.EnvironmentStore;

import java.util.UUID;
import java.util.logging.Logger;

public final class ProvisioningWorker {
    @FunctionalInterface
    public interface RetryScheduler {
        void schedule(Runnable task, long delayMillis);
    }

    private static final Logger LOG = Logger.getLogger(ProvisioningWorker.class.getName());
    private static final int MAX_ATTEMPTS = 3;
    private static final long INITIAL_DELAY_MS = 250;

    private final EnvironmentStore store;
    private final Provider provider;
    private final RetryScheduler retries;

    public ProvisioningWorker(EnvironmentStore store, Provider provider, RetryScheduler retries) {
        this.store = store;
        this.provider = provider;
        this.retries = retries;
    }

    public void provision(UUID id) {
        Environment environment = store.get(id);
        if (environment.status() != Environment.Status.PROVISIONING) {
            return;
        }
        attempt(environment, 1);
    }

    private void attempt(Environment environment, int number) {
        UUID id = environment.id();
        Allocation allocation = Allocation.request(environment.name());
        try {
            provider.reserve(allocation);
            if (store.markReady(id, allocation.token())) {
                LOG.fine(() -> "Provisioned environment " + id);
            } else {
                LOG.fine(() -> "Releasing unpublished allocation for " + id);
                provider.release(allocation.token());
            }
        } catch (ProviderException failure) {
            if (number < MAX_ATTEMPTS) {
                long delay = INITIAL_DELAY_MS << (number - 1);
                LOG.info(() -> "Retrying " + id + " in " + delay + " ms after " + failure.reason());
                retries.schedule(() -> attempt(environment, number + 1), delay);
                return;
            }
            provider.release(allocation.token());
            store.markFailed(id, failure.reason().name());
            LOG.warning(() -> "Provisioning failed for " + id + " (" + failure.reason() + ")");
        }
    }
}
