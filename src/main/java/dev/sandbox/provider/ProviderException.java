package dev.sandbox.provider;

public final class ProviderException extends Exception {
    public enum Reason { UNAVAILABLE, TIMEOUT, REJECTED }

    private final Reason reason;

    public ProviderException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
