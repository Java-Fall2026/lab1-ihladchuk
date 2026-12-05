package ua.store.util;

import ua.store.model.OrderItem;
import ua.store.model.OrderStatus;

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

    public static String availableAction(OrderStatus status) {
        ValidationHelper.requireNotNull(status, "Order status");
        return switch (status) {
            case NEW -> "Очікує оплати (можна скасувати)";
            case PAID -> "Готується до відправки (можна скасувати)";
            case SHIPPED -> "У дорозі (відстеження доставки)";
            case DELIVERED -> "Замовлення завершено";
            case CANCELLED -> "Замовлення скасовано";
        };
    }

    public static String priceChangeNote(OrderItem item) {
        double diff = priceDifference(item);
        return switch (Double.compare(diff, 0.0)) {
            case -1 -> "Товар подорожчав на " + FormatHelper.formatMoney(-diff);
            case 1 -> "Товар подешевшав на " + FormatHelper.formatMoney(diff);
            default -> "Ціна товару не змінилась";
        };
    }
}
