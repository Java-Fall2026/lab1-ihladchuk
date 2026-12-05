package ua.store.exception;

public class UnsupportedMediaTypeException extends ApiException {

    public UnsupportedMediaTypeException(String message) {
        super(415, "Unsupported Media Type", message, "Непідтримуваний Content-Type; очікується application/json");
    }
}
