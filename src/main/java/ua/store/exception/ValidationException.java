package ua.store.exception;

import ua.store.web.ViolationError;

import java.util.List;

public class ValidationException extends ApiException {

    public ValidationException(String message, List<ViolationError> violations) {
        super(400, "Bad Request", message, "Тіло запиту не пройшло валідацію", violations, null);
    }
}
