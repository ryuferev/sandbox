package dev.sandbox.provider;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static dev.sandbox.provider.ProviderException.Reason.REJECTED;
import static dev.sandbox.provider.ProviderException.Reason.UNAVAILABLE;

public final class SimulatedProvider implements Provider {
    private final Map<UUID, Allocation> active = new HashMap<>();
    private final int capacity;

    public SimulatedProvider(int capacity) {
        this.capacity = capacity;
    }

    @Override
    public synchronized void reserve(Allocation allocation) throws ProviderException {
        if (allocation.equals(active.get(allocation.token()))) {
            return;
        }
        if (active.containsKey(allocation.token()) || allocation.name().startsWith("system-")) {
            throw new ProviderException(REJECTED, "Invalid allocation");
        }
        if (active.size() >= capacity) {
            throw new ProviderException(UNAVAILABLE, "Provider at capacity");
        }
        active.put(allocation.token(), allocation);
    }

    @Override
    public synchronized void release(UUID token) {
        active.remove(token);
    }

    public synchronized int activeCount() {
        return active.size();
    }
}
