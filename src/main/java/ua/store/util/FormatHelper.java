package ua.store.util;

import java.util.Locale;

final class FormatHelper {

    private FormatHelper() {
    }

    static String normalize(String value) {
        return value == null ? null : value.trim();
    }

    static String normalizeLower(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    static String normalizeUpper(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    static String capitalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }
        if (trimmed.length() == 1) {
            return trimmed.toUpperCase(Locale.ROOT);
        }
        return Character.toUpperCase(trimmed.charAt(0))
                + trimmed.substring(1).toLowerCase(Locale.ROOT);
    }

    static String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }
}
