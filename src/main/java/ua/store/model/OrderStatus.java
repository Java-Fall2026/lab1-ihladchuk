package ua.store.model;

public enum OrderStatus {
    NEW("Нове замовлення"),
    PAID("Оплачено"),
    SHIPPED("Відправлено"),
    DELIVERED("Доставлено"),
    CANCELLED("Скасовано");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
