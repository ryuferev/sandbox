package dev.sandbox.worker;

import dev.sandbox.model.Environment;
import dev.sandbox.provider.Allocation;
import dev.sandbox.provider.Provider;
import dev.sandbox.provider.ProviderException;
import dev.sandbox.repository.EnvironmentStore;

import java.util.UUID;

public final class ProvisioningWorker {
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
            if (!store.markReady(id, allocation.token())) {
                provider.release(allocation.token());
            }
        } catch (ProviderException failure) {
            provider.release(allocation.token());
            store.markFailed(id, failure.reason().name());
        }
    }
}
