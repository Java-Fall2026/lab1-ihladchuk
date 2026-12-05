package ua.store.web;

import java.util.List;

public record ApiError(
        int status,
        String error,
        String message,
        String path,
        List<ViolationError> violations) {

    public ApiError {
        violations = violations == null ? List.of() : List.copyOf(violations);
    }
}
