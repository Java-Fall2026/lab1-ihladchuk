package ua.store;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;
import ua.store.repository.SortOrder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Lab5StreamRepositoryTest {

    @Test
    @DisplayName("Should sort products and orders using natural Comparable order")
    void shouldSortByNaturalOrder() {
        List<Product> products = new ArrayList<>(List.of(
                Product.of("SKU-3", "C", 300.0),
                Product.of("SKU-1", "A", 100.0),
                Product.of("SKU-2", "B", 200.0)));
        Collections.sort(products);

        assertEquals(List.of("SKU-1", "SKU-2", "SKU-3"),
                products.stream().map(Product::getSku).toList());
    }

    @Test
    @DisplayName("Should order equal first keys by secondary key in multi-level comparator")
    void shouldSortWithMultiLevelComparator() {
        ProductRepository repo = new ProductRepository();
        repo.add(Product.of("SKU-1", "Zebra", 500.0));
        repo.add(Product.of("SKU-2", "Alpha", 500.0));
        repo.add(Product.of("SKU-3", "Budget", 100.0));

        List<Product> sorted = repo.sortByPriceDescThenTitle();

        assertEquals(List.of("SKU-2", "SKU-1", "SKU-3"),
                sorted.stream().map(Product::getSku).toList());
    }

    @Test
    @DisplayName("Should return mutually reversed lists for ASC and DESC identity sorting")
    void shouldSortByIdentityAscAndDesc() {
        ProductRepository repo = new ProductRepository();
        repo.add(Product.of("SKU-B", "B", 200.0));
        repo.add(Product.of("SKU-A", "A", 100.0));
        repo.add(Product.of("SKU-C", "C", 300.0));

        List<Product> asc = repo.findAllSortedByIdentity(SortOrder.ASC);
        List<Product> desc = repo.findAllSortedByIdentity(SortOrder.DESC);

        assertEquals(List.of("SKU-A", "SKU-B", "SKU-C"),
                asc.stream().map(Product::getSku).toList());
        assertEquals(List.of("SKU-C", "SKU-B", "SKU-A"),
                desc.stream().map(Product::getSku).toList());
    }

    @Test
    @DisplayName("Should sort fractional prices with difference less than 1 accurately")
    void shouldSortFractionalPricesAccurately() {
        ProductRepository repo = new ProductRepository();
        repo.add(Product.of("SKU-2", "Item 2", 100.20));
        repo.add(Product.of("SKU-1", "Item 1", 100.10));

        List<Product> sorted = repo.sortByPriceAsc();

        assertEquals(List.of("SKU-1", "SKU-2"),
                sorted.stream().map(Product::getSku).toList());
    }

    @Test
    @DisplayName("Should keep only one element in TreeSet when comparator treats distinct items as equal")
    void shouldDeduplicateInTreeSetByComparator() {
        Set<Product> byPrice = new TreeSet<>(Comparator.comparingDouble(Product::getPrice));
        byPrice.add(Product.of("SKU-1", "Mouse", 500.0));
        byPrice.add(Product.of("SKU-2", "Keyboard", 500.0));

        assertEquals(1, byPrice.size());
    }

    @Test
    @DisplayName("Should find products by title substring and range without out-of-bounds items")
    void shouldFilterByTitleAndPriceRange() {
        ProductRepository repo = new ProductRepository();
        repo.add(Product.of("SKU-1", "Gaming Mouse", 499.0));
        repo.add(Product.of("SKU-2", "Office Mouse", 500.0));
        repo.add(Product.of("SKU-3", "Pro Mouse", 1500.0));
        repo.add(Product.of("SKU-4", "Monitor", 1000.0));

        assertEquals(3, repo.findByTitleContains("mouse").size());
        List<Product> inRange = repo.findByPriceRange(500.0, 1000.0);
        assertEquals(List.of("SKU-2", "SKU-4"),
                inRange.stream().map(Product::getSku).toList());
    }

    @Test
    @DisplayName("Should require both conditions in combined search methods")
    void shouldRequireBothConditionsInCombinedSearch() {
        ProductRepository productRepo = new ProductRepository();
        productRepo.add(Product.of("SKU-1", "Gaming Mouse", 800.0));
        productRepo.add(Product.of("SKU-2", "Gaming Monitor", 5000.0));
        productRepo.add(Product.of("SKU-3", "Office Cable", 200.0));

        List<Product> foundProducts = productRepo.findByTitleAndMaxPrice("gaming", 1000.0, 5);
        assertEquals(List.of("SKU-1"), foundProducts.stream().map(Product::getSku).toList());

        OrderRepository orderRepo = new OrderRepository();
        Customer c = new Customer("a@b.com", "Ivan", "123");
        orderRepo.add(new Order("ORD-1", c, LocalDate.now(), OrderStatus.PAID, 2000.0));
        orderRepo.add(new Order("ORD-2", c, LocalDate.now(), OrderStatus.PAID, 300.0));
        orderRepo.add(new Order("ORD-3", c, LocalDate.now(), OrderStatus.NEW, 5000.0));

        List<Order> foundOrders = orderRepo.findByStatusAndMinAmount(OrderStatus.PAID, 1000.0);
        assertEquals(List.of("ORD-1"), foundOrders.stream().map(Order::getOrderId).toList());
    }

    @Test
    @DisplayName("Should return Optional.empty when single-item search has no matches")
    void shouldReturnEmptyOptionalWhenNoMatch() {
        ProductRepository productRepo = new ProductRepository();
        productRepo.add(Product.of("SKU-1", "Laptop", 25000.0));

        OrderRepository orderRepo = new OrderRepository();
        Customer c = new Customer("a@b.com", "Ivan", "123");
        orderRepo.add(new Order("ORD-1", c, LocalDate.now(), OrderStatus.NEW, 500.0));

        assertEquals(Optional.empty(), productRepo.findFirstCheaperThan(1000.0));
        assertEquals(Optional.empty(), orderRepo.findFirstByStatus(OrderStatus.DELIVERED));
    }

    @Test
    @DisplayName("Should group and count orders by status accurately")
    void shouldGroupAndCountOrdersByStatus() {
        OrderRepository repo = new OrderRepository();
        Customer c = new Customer("a@b.com", "Ivan", "123");
        repo.add(new Order("ORD-1", c, LocalDate.now(), OrderStatus.NEW, 100.0));
        repo.add(new Order("ORD-2", c, LocalDate.now(), OrderStatus.NEW, 200.0));
        repo.add(new Order("ORD-3", c, LocalDate.now(), OrderStatus.PAID, 300.0));

        Map<OrderStatus, List<Order>> grouped = repo.groupByStatus();
        Map<OrderStatus, Long> counts = repo.countByStatus();

        assertEquals(2, grouped.size());
        assertEquals(2, grouped.get(OrderStatus.NEW).size());
        assertEquals(2L, counts.get(OrderStatus.NEW));
        assertEquals(1L, counts.get(OrderStatus.PAID));
    }

    @Test
    @DisplayName("Should return zero on aggregation of empty repositories")
    void shouldAggregateEmptyRepositorySafely() {
        ProductRepository emptyProducts = new ProductRepository();
        OrderRepository emptyOrders = new OrderRepository();

        assertEquals(0.0, emptyProducts.totalCatalogPrice(), 1e-9);
        assertEquals(0.0, emptyOrders.totalRevenue(), 1e-9);
    }

    @Test
    @DisplayName("Should throw IllegalStateException when consuming stream twice")
    void shouldThrowWhenReusingStream() {
        ProductRepository repo = new ProductRepository();
        repo.add(Product.of("SKU-1", "Mouse", 500.0));

        Stream<Product> stream = repo.streamAll();
        assertEquals(1L, stream.count());
        assertThrows(IllegalStateException.class, () -> stream.toList());
    }

    @Test
    @DisplayName("Should filter orders by date range and return distinct customer emails")
    void shouldFilterByDateRangeAndDistinctEmails() {
        OrderRepository repo = new OrderRepository();
        Customer ivan = new Customer("ivan@mail.com", "Ivan", "111");
        Customer olena = new Customer("olena@mail.com", "Olena", "222");
        LocalDate today = LocalDate.now();
        repo.add(new Order("ORD-1", olena, today.minusDays(5), OrderStatus.NEW, 100.0));
        repo.add(new Order("ORD-2", ivan, today.minusDays(1), OrderStatus.PAID, 200.0));
        repo.add(new Order("ORD-3", olena, today, OrderStatus.SHIPPED, 300.0));

        List<Order> recent = repo.findByDateRange(today.minusDays(1), today);
        assertEquals(List.of("ORD-2", "ORD-3"), recent.stream().map(Order::getOrderId).toList());
        assertEquals(List.of("ivan@mail.com", "olena@mail.com"), repo.findDistinctCustomerEmails());
    }
}
