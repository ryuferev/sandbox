package dev.sandbox.worker;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Allocation;
import dev.sandbox.provider.Provider;
import dev.sandbox.provider.ProviderException;
import dev.sandbox.repository.EnvironmentStore;

import java.util.UUID;
import java.util.logging.Logger;

public final class ProvisioningWorker {
    private static final Logger LOG = Logger.getLogger(ProvisioningWorker.class.getName());
    private final EnvironmentStore store;
    private final Provider provider;

    public ProvisioningWorker(EnvironmentStore store, Provider provider) {
        this.store = store;
        this.provider = provider;
    }

    public void provision(UUID id) {
        Environment environment = store.get(id);
        if (environment.status() != Environment.Status.PROVISIONING) {
            return;
        }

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
            provider.release(allocation.token());
            store.markFailed(id, failure.reason().name());
            LOG.warning(() -> "Provisioning failed for " + id + " (" + failure.reason() + ")");
        }
    }
}
