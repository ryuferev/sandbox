package dev.sandbox.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;
import java.util.UUID;

public record Environment(UUID id, String name, Instant createdAt, Status status,
                          @JsonIgnore UUID allocationToken, String failure) {
    public enum Status { PROVISIONING, READY, FAILED, DELETED }

    public static Environment requested(String name, Instant now) {
        return new Environment(UUID.randomUUID(), name, now, Status.PROVISIONING, null, null);
    }

    public Environment ready(UUID token) {
        return new Environment(id, name, createdAt, Status.READY, token, null);
    }

    public Environment failed(String reason) {
        return new Environment(id, name, createdAt, Status.FAILED, null, reason);
    }

    public Environment deleted() {
        return new Environment(id, name, createdAt, Status.DELETED, null, null);
    }
}
