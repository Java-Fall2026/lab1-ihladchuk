package ua.store.util;

import java.time.LocalDate;
import java.util.List;

final class ValidationHelper {

    static final int MIN_QUANTITY = 1;
    static final int MAX_QUANTITY = 1000;
    static final List<String> ALLOWED_STATUSES =
            List.of("NEW", "PAID", "SHIPPED", "DELIVERED", "CANCELLED");

    private ValidationHelper() {
    }

    static <T> T requireNotNull(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be null");
        }
        return value;
    }

    static String requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    static double requirePositive(double value, String fieldName) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0, got: " + value);
        }
        return value;
    }

    static double requireNonNegative(double value, String fieldName) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(fieldName + " must be >= 0, got: " + value);
        }
        return value;
    }

    static int requireInRange(int value, int min, int max, String fieldName) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " must be between " + min + " and " + max + ", got: " + value);
        }
        return value;
    }

    static LocalDate requireNotInFuture(LocalDate date, String fieldName) {
        requireNotNull(date, fieldName);
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(fieldName + " must not be in the future, got: " + date);
        }
        return date;
    }

    static String requireAllowedValue(String value, List<String> allowed, String fieldName) {
        requireNotBlank(value, fieldName);
        if (!allowed.contains(value)) {
            throw new IllegalArgumentException(
                    fieldName + " must be one of " + allowed + ", got: " + value);
        }
        return value;
    }
}
