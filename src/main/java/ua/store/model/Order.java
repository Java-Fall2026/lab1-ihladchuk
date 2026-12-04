package ua.store.model;

import ua.common.BaseEntity;
import ua.store.util.StoreUtils;

import java.time.LocalDate;
import java.util.Objects;

public class Order extends BaseEntity {

    private final String orderId;
    private final Customer customer;
    private final LocalDate orderDate;
    private String status;
    private double totalAmount;

    public Order(String orderId, Customer customer, LocalDate orderDate, String status, double totalAmount) {
        super();
        this.orderId = StoreUtils.requireNotBlank(orderId, "Order ID");
        this.customer = StoreUtils.requireNotNull(customer, "Customer");
        this.orderDate = StoreUtils.requireNotInFuture(orderDate, "Order date");
        setStatus(status);
        setTotalAmount(totalAmount);
    }

    public String getOrderId() {
        return orderId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public String getStatus() {
        return status;
    }

    public final void setStatus(String status) {
        this.status = StoreUtils.normalizeOrderStatus(status);
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public final void setTotalAmount(double totalAmount) {
        this.totalAmount = StoreUtils.requireNonNegative(totalAmount, "Order total amount");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Order order = (Order) o;
        return Objects.equals(orderId, order.orderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId);
    }

    @Override
    public String toString() {
        return "Order{" +
                "orderId='" + orderId + '\'' +
                ", customerEmail='" + customer.getEmail() + '\'' +
                ", orderDate=" + orderDate +
                ", status='" + status + '\'' +
                ", totalAmount=" + StoreUtils.formatMoney(totalAmount) +
                ", createdAt=" + createdAt +
                '}';
    }
}
