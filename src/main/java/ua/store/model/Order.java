package ua.store.model;

import ua.store.util.StoreUtils;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;

public class Order implements Comparable<Order> {

    private static final Comparator<Order> NATURAL_ORDER =
            Comparator.comparing(Order::getOrderDate).thenComparing(Order::getOrderId);

    private final String orderId;
    private final Customer customer;
    private final LocalDate orderDate;
    private OrderStatus status;
    private double totalAmount;

    public Order(String orderId, Customer customer, LocalDate orderDate, OrderStatus status, double totalAmount) {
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

    public OrderStatus getStatus() {
        return status;
    }

    public final void setStatus(OrderStatus status) {
        this.status = StoreUtils.requireNotNull(status, "Order status");
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public final void setTotalAmount(double totalAmount) {
        this.totalAmount = StoreUtils.requireNonNegative(totalAmount, "Order total amount");
    }

    @Override
    public int compareTo(Order other) {
        return NATURAL_ORDER.compare(this, other);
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
                ", customerEmail='" + customer.email() + '\'' +
                ", orderDate=" + orderDate +
                ", status=" + status +
                ", totalAmount=" + StoreUtils.formatMoney(totalAmount) +
                '}';
    }
}
