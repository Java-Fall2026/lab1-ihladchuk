package ua.store.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import ua.store.exception.BadRequestException;
import ua.store.exception.UnsupportedMediaTypeException;
import ua.store.exception.ValidationException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class JsonSupport {

    private final ObjectMapper mapper;
    private final Validator validator;

    public JsonSupport(ObjectMapper mapper, Validator validator) {
        if (mapper == null || validator == null) {
            throw new IllegalArgumentException("ObjectMapper and Validator must not be null");
        }
        this.mapper = mapper;
        this.validator = validator;
    }

    public <T> T readValid(HttpServletRequest request, Class<T> type) throws IOException {
        String contentType = request.getContentType();
        if (!isJsonContentType(contentType)) {
            throw new UnsupportedMediaTypeException("Unsupported Content-Type: " + contentType);
        }

        T body;
        try {
            body = mapper.readValue(request.getInputStream(), type);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new BadRequestException(
                    "Invalid JSON request body: " + e.getMessage(),
                    "Некоректний JSON або невідомі поля в тілі запиту",
                    e);
        }

        if (body == null) {
            throw new BadRequestException("Request body is empty", "Тіло запиту не може бути порожнім");
        }

        Set<ConstraintViolation<T>> violations = validator.validate(body);
        if (!violations.isEmpty()) {
            List<ViolationError> errors = violations.stream()
                    .map(JsonSupport::toViolationError)
                    .sorted(Comparator.comparing(ViolationError::field).thenComparing(ViolationError::message))
                    .toList();
            throw new ValidationException("Request body failed validation", errors);
        }
        return body;
    }

    public <T> void write(HttpServletResponse response, int status, T body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json; charset=UTF-8");
        mapper.writeValue(response.getOutputStream(), body);
    }

    private static boolean isJsonContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return false;
        }
        String mediaType = contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        return "application/json".equals(mediaType);
    }

    private static <T> ViolationError toViolationError(ConstraintViolation<T> violation) {
        String path = violation.getPropertyPath().toString();
        String field = path.isBlank() ? violation.getRootBeanClass().getSimpleName() : path;
        return new ViolationError(field, violation.getMessage());
    }
}
