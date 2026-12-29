package dev.sandbox.provider;

import java.util.UUID;

/** The provider uses the allocation token as its idempotency key. */
public record Allocation(UUID token, String name) {
    public static Allocation request(String name) {
        return new Allocation(UUID.randomUUID(), name);
    }
}
