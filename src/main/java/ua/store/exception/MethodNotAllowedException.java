package ua.store.exception;

public class MethodNotAllowedException extends ApiException {

    public MethodNotAllowedException(String message) {
        super(405, "Method Not Allowed", message, "HTTP-метод не підтримується для цього шляху");
    }
}
