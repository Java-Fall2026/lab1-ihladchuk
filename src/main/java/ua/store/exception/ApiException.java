package ua.store.exception;

import ua.store.web.ViolationError;

import java.util.List;

public class ApiException extends RuntimeException {

    private final int status;
    private final String error;
    private final String userMessage;
    private final List<ViolationError> violations;

    public ApiException(int status, String error, String message, String userMessage) {
        this(status, error, message, userMessage, List.of(), null);
    }

    public ApiException(int status, String error, String message, String userMessage, Throwable cause) {
        this(status, error, message, userMessage, List.of(), cause);
    }

    public ApiException(
            int status,
            String error,
            String message,
            String userMessage,
            List<ViolationError> violations,
            Throwable cause) {
        super(message, cause);
        this.status = status;
        this.error = error;
        this.userMessage = userMessage;
        this.violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public List<ViolationError> getViolations() {
        return violations;
    }
}
