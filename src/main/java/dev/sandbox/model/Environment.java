package dev.sandbox.model;

import java.time.Instant;
import java.util.UUID;

public record Environment(UUID id, String name, Instant createdAt, Status status) {
    public enum Status { PROVISIONING }

    public static Environment requested(String name, Instant now) {
        return new Environment(UUID.randomUUID(), name, now, Status.PROVISIONING);
    }
}
