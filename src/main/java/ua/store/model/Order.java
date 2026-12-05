package ua.store.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import ua.store.util.StoreUtils;
import ua.store.validation.ValidOrderState;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;

@ValidOrderState
public class Order implements Comparable<Order> {

    private static final Comparator<Order> NATURAL_ORDER =
            Comparator.comparing(Order::getOrderDate, Comparator.nullsLast(LocalDate::compareTo))
                    .thenComparing(Order::getOrderId, Comparator.nullsLast(String::compareTo));

    @NotBlank(message = "Ідентифікатор замовлення не може бути порожнім")
    @Pattern(regexp = "^ORD-[0-9]{4,6}$", message = "Ідентифікатор замовлення повинен відповідати формату ORD-XXXX")
    private final String orderId;

    @NotNull(message = "Клієнт замовлення обов'язковий")
    @Valid
    private final Customer customer;

    @NotNull(message = "Дата замовлення обов'язкова")
    @PastOrPresent(message = "Дата замовлення не може бути в майбутньому")
    private final LocalDate orderDate;

    @NotNull(message = "Статус замовлення обов'язковий")
    private OrderStatus status;

    @PositiveOrZero(message = "Сума замовлення не може бути від'ємною")
    private double totalAmount;

    @JsonCreator
    public Order(
            @JsonProperty("orderId") String orderId,
            @JsonProperty("customer") Customer customer,
            @JsonProperty("orderDate") LocalDate orderDate,
            @JsonProperty("status") OrderStatus status,
            @JsonProperty("totalAmount") double totalAmount) {
        this.orderId = orderId == null ? null : orderId.trim();
        this.customer = customer;
        this.orderDate = orderDate;
        this.status = status;
        this.totalAmount = totalAmount;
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
        this.status = status;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public final void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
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
                ", customerEmail='" + (customer == null ? null : customer.email()) + '\'' +
                ", orderDate=" + orderDate +
                ", status=" + status +
                ", totalAmount=" + StoreUtils.formatMoney(totalAmount) +
                '}';
    }
}
