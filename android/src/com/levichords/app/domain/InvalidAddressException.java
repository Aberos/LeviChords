package com.levichords.app.domain;

public final class InvalidAddressException extends Exception {
    public enum Reason {
        INVALID,
        INSECURE
    }

    private final Reason reason;

    InvalidAddressException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
