package ua.store.util;

import ua.store.model.OrderItem;

import java.time.LocalDate;

public final class StoreUtils {

    private StoreUtils() {
    }

    public static <T> T requireNotNull(T value, String fieldName) {
        return ValidationHelper.requireNotNull(value, fieldName);
    }

    public static String requireNotBlank(String value, String fieldName) {
        ValidationHelper.requireNotBlank(value, fieldName);
        return FormatHelper.normalize(value);
    }

    public static String normalizeEmail(String email) {
        ValidationHelper.requireNotBlank(email, "Email");
        return FormatHelper.normalizeLower(email);
    }

    public static String normalizeSku(String sku) {
        ValidationHelper.requireNotBlank(sku, "SKU");
        return FormatHelper.normalizeUpper(sku);
    }

    public static String normalizeOrderStatus(String status) {
        ValidationHelper.requireNotBlank(status, "Order status");
        String upper = FormatHelper.normalizeUpper(status);
        return ValidationHelper.requireAllowedValue(upper, ValidationHelper.ALLOWED_STATUSES, "Order status");
    }

    public static double requirePositive(double value, String fieldName) {
        return ValidationHelper.requirePositive(value, fieldName);
    }

    public static double requireNonNegative(double value, String fieldName) {
        return ValidationHelper.requireNonNegative(value, fieldName);
    }

    public static int requireQuantity(int quantity) {
        return ValidationHelper.requireInRange(
                quantity, ValidationHelper.MIN_QUANTITY, ValidationHelper.MAX_QUANTITY, "Quantity");
    }

    public static LocalDate requireNotInFuture(LocalDate date, String fieldName) {
        return ValidationHelper.requireNotInFuture(date, fieldName);
    }

    public static String capitalize(String value) {
        return FormatHelper.capitalize(value);
    }

    public static String formatMoney(double amount) {
        return FormatHelper.formatMoney(amount);
    }

    public static double lineTotal(OrderItem item) {
        ValidationHelper.requireNotNull(item, "OrderItem");
        return item.getQuantity() * item.getUnitPrice();
    }

    public static double priceDifference(OrderItem item) {
        ValidationHelper.requireNotNull(item, "OrderItem");
        return item.getUnitPrice() - item.getProduct().getPrice();
    }
}
