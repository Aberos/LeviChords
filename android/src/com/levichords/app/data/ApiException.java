package com.levichords.app.data;

import java.util.Collections;
import java.util.Map;

public final class ApiException extends Exception {
    public enum Reason {
        UNREACHABLE,
        INVALID_RESPONSE,
        REJECTED
    }

    private static final int UNAUTHORIZED = 401;
    private static final int FORBIDDEN = 403;

    private final Reason reason;
    private final int statusCode;
    private final String serverMessage;
    private final Map<String, String> fieldErrors;

    private ApiException(Reason reason, int statusCode, String serverMessage, Map<String, String> fieldErrors,
                         Throwable cause) {
        super(reason.name() + " " + statusCode, cause);
        this.reason = reason;
        this.statusCode = statusCode;
        this.serverMessage = serverMessage;
        this.fieldErrors = fieldErrors;
    }

    static ApiException unreachable(Throwable cause) {
        return new ApiException(Reason.UNREACHABLE, 0, null, Collections.<String, String>emptyMap(), cause);
    }

    static ApiException invalidResponse(int statusCode, Throwable cause) {
        return new ApiException(Reason.INVALID_RESPONSE, statusCode, null, Collections.<String, String>emptyMap(),
                cause);
    }

    static ApiException rejected(int statusCode, String serverMessage, Map<String, String> fieldErrors) {
        return new ApiException(Reason.REJECTED, statusCode, serverMessage, fieldErrors, null);
    }

    public Reason reason() {
        return reason;
    }

    public int statusCode() {
        return statusCode;
    }

    public String serverMessage() {
        return serverMessage;
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }

    public boolean isUnauthorized() {
        return reason == Reason.REJECTED && statusCode == UNAUTHORIZED;
    }

    public boolean isForbidden() {
        return reason == Reason.REJECTED && statusCode == FORBIDDEN;
    }
}
