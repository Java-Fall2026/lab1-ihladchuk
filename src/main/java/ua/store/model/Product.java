package ua.store.model;

import ua.common.BaseEntity;
import ua.store.util.StoreUtils;

import java.util.Objects;

public class Product extends BaseEntity {

    private final String sku;
    private final String title;
    private double price;

    private Product(String sku, String title, double price) {
        super();
        this.sku = StoreUtils.normalizeSku(sku);
        this.title = StoreUtils.requireNotBlank(title, "Product title");
        setPrice(price);
    }

    public static Product of(String sku, String title, double price) {
        return new Product(sku, title, price);
    }

    public String getSku() {
        return sku;
    }

    public String getTitle() {
        return title;
    }

    public double getPrice() {
        return price;
    }

    public final void setPrice(double price) {
        this.price = StoreUtils.requirePositive(price, "Product price");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Product product = (Product) o;
        return Objects.equals(sku, product.sku);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sku);
    }

    @Override
    public String toString() {
        return "Product{" +
                "sku='" + sku + '\'' +
                ", title='" + title + '\'' +
                ", price=" + StoreUtils.formatMoney(price) +
                ", createdAt=" + createdAt +
                '}';
    }
}
