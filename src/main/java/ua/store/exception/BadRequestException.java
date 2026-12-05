package ua.store.exception;

public class BadRequestException extends ApiException {

    public BadRequestException(String message, String userMessage) {
        super(400, "Bad Request", message, userMessage);
    }

    public BadRequestException(String message, String userMessage, Throwable cause) {
        super(400, "Bad Request", message, userMessage, cause);
    }
}
