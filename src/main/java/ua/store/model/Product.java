package ua.store.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ua.store.util.StoreUtils;

import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;

public class Product implements Comparable<Product> {

    private static final Comparator<Product> NATURAL_ORDER =
            Comparator.comparing(Product::getSku, Comparator.nullsLast(String::compareTo));

    @NotBlank(message = "Артикул товару не може бути порожнім")
    @Pattern(regexp = "^PROD-[0-9]{3,6}$", message = "Артикул повинен відповідати формату PROD-XXX")
    private final String sku;

    @NotBlank(message = "Назва товару не може бути порожньою")
    @Size(min = 2, max = 120, message = "Назва товару повинна містити від 2 до 120 символів")
    private final String title;

    @Positive(message = "Ціна товару повинна бути більшою за 0")
    private double price;

    private Product(String sku, String title, double price) {
        this.sku = sku == null ? null : sku.trim().toUpperCase(Locale.ROOT);
        this.title = title == null ? null : title.trim();
        this.price = price;
    }

    @JsonCreator
    public static Product of(
            @JsonProperty("sku") String sku,
            @JsonProperty("title") String title,
            @JsonProperty("price") double price) {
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
        this.price = price;
    }

    @Override
    public int compareTo(Product other) {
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
                '}';
    }
}
