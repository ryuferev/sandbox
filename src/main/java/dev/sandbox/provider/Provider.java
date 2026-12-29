package dev.sandbox.provider;

import java.util.UUID;

public interface Provider {
    /**
     * Replaying an active allocation with its original token is safe.
     * Names are labels. Multiple allocations may share a name.
     * A timeout can occur after the provider commits the allocation.
     */
    void reserve(Allocation allocation) throws ProviderException;

    /** Release by token, including when the result of reserve is unknown. Missing tokens are safe. */
    void release(UUID token);
}
