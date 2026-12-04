package ua.store.model;

import ua.common.BaseEntity;
import ua.store.util.StoreUtils;

import java.util.Objects;

public class OrderItem extends BaseEntity {

    private final Order order;
    private final Product product;
    private int quantity;
    private final double unitPrice;

    public OrderItem(Order order, Product product, int quantity, double unitPrice) {
        super();
        this.order = StoreUtils.requireNotNull(order, "Order");
        this.product = StoreUtils.requireNotNull(product, "Product");
        setQuantity(quantity);
        this.unitPrice = StoreUtils.requirePositive(unitPrice, "Unit price");
    }

    public Order getOrder() {
        return order;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public final void setQuantity(int quantity) {
        this.quantity = StoreUtils.requireQuantity(quantity);
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double lineTotal() {
        return StoreUtils.lineTotal(this);
    }

    public double priceDifference() {
        return StoreUtils.priceDifference(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OrderItem orderItem = (OrderItem) o;
        return Objects.equals(order, orderItem.order)
                && Objects.equals(product, orderItem.product);
    }

    @Override
    public int hashCode() {
        return Objects.hash(order, product);
    }

    @Override
    public String toString() {
        return "OrderItem{" +
                "orderId='" + order.getOrderId() + '\'' +
                ", productSku='" + product.getSku() + '\'' +
                ", quantity=" + quantity +
                ", unitPrice=" + StoreUtils.formatMoney(unitPrice) +
                ", createdAt=" + createdAt +
                '}';
    }
}
