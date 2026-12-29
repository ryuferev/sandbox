package dev.sandbox.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;
import java.util.UUID;

public record Environment(UUID id, String name, Instant createdAt, Instant expiresAt, Status status,
                          @JsonIgnore UUID allocationToken, String failure) {
    public enum Status { PROVISIONING, READY, FAILED, DELETED, EXPIRED }

    public static Environment requested(String name, Instant now, Instant expiresAt) {
        return new Environment(UUID.randomUUID(), name, now, expiresAt, Status.PROVISIONING, null, null);
    }

    public Environment ready(UUID token) {
        return new Environment(id, name, createdAt, expiresAt, Status.READY, token, null);
    }

    public Environment failed(String reason) {
        return new Environment(id, name, createdAt, expiresAt, Status.FAILED, null, reason);
    }

    public Environment deleted() {
        return new Environment(id, name, createdAt, expiresAt, Status.DELETED, null, null);
    }

    public boolean dueAt(Instant now) {
        return (status == Status.PROVISIONING || status == Status.READY) && !now.isBefore(expiresAt);
    }

    public Environment expired() {
        return new Environment(id, name, createdAt, expiresAt, Status.EXPIRED, null, null);
    }
}
