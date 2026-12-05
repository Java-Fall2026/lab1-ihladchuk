package ua.store.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.model.Order;
import ua.store.model.OrderStatus;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class OrderRepository extends GenericRepository<Order> {

    private static final Logger log = LoggerFactory.getLogger(OrderRepository.class);

    public OrderRepository() {
        super(Order.class, Order::getOrderId);
    }

    public List<Order> sortByTotalAmountDescThenDate() {
        List<Order> result = findAllSorted(
                Comparator.comparingDouble(Order::getTotalAmount)
                        .reversed()
                        .thenComparing(Order::getOrderDate, Comparator.nullsLast(LocalDate::compareTo)));
        log.info("Sorted {} orders by totalAmount descending then date", result.size());
        return result;
    }

    public List<Order> sortByStatusThenOrderId() {
        List<Order> result = findAllSorted(
                Comparator.comparing(Order::getStatus).thenComparing(Order::getOrderId));
        log.info("Sorted {} orders by status then orderId", result.size());
        return result;
    }

    public List<Order> findByCustomerEmail(String email) {
        if (email == null || email.isBlank()) {
            log.error("Order search failed: customer email must not be blank");
            throw new IllegalArgumentException("Customer email must not be blank");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        List<Order> result = streamAll()
                .filter(o -> o.getCustomer().email().equals(normalized))
                .sorted(Comparator.comparing(Order::getOrderDate))
                .toList();
        logSearchResult("customerEmail='" + normalized + "'", result.size());
        return result;
    }

    public List<Order> findByDateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            log.error("Invalid order date range: {}..{}", from, to);
            throw new IllegalArgumentException("Invalid date range: " + from + ".." + to);
        }
        List<Order> result = streamAll()
                .filter(o -> !o.getOrderDate().isBefore(from) && !o.getOrderDate().isAfter(to))
                .sorted()
                .toList();
        logSearchResult("orderDate in [" + from + ", " + to + "]", result.size());
        return result;
    }

    public List<Order> findByStatusAndMinAmount(OrderStatus status, double minAmount) {
        if (status == null || minAmount < 0) {
            log.error("Invalid parameters for combined order search: status={}, minAmount={}", status, minAmount);
            throw new IllegalArgumentException("Status must not be null and minAmount must be >= 0");
        }
        List<Order> result = streamAll()
                .filter(o -> o.getStatus() == status && o.getTotalAmount() >= minAmount)
                .sorted(Comparator.comparingDouble(Order::getTotalAmount).reversed())
                .toList();
        logSearchResult("status=" + status + " and totalAmount >= " + minAmount, result.size());
        return result;
    }

    public List<String> findDistinctCustomerEmails() {
        List<String> emails = streamAll()
                .map(o -> o.getCustomer().email())
                .distinct()
                .sorted()
                .toList();
        logSearchResult("distinct customer emails", emails.size());
        return emails;
    }

    public Optional<Order> findFirstByStatus(OrderStatus status) {
        if (status == null) {
            log.error("Order lookup failed: status must not be null");
            throw new IllegalArgumentException("Status must not be null");
        }
        Optional<Order> found = streamAll()
                .filter(o -> o.getStatus() == status)
                .sorted()
                .findFirst();
        if (found.isPresent()) {
            log.info("Found order for status {}: {}", status, found.get().getOrderId());
        } else {
            log.warn("No order found for status {}", status);
        }
        return found;
    }

    public Map<OrderStatus, List<Order>> groupByStatus() {
        Map<OrderStatus, List<Order>> grouped = streamAll()
                .collect(Collectors.groupingBy(Order::getStatus));
        log.info("Grouped {} orders into {} status groups", size(), grouped.size());
        return grouped;
    }

    public Map<OrderStatus, Long> countByStatus() {
        Map<OrderStatus, Long> counts = streamAll()
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
        log.info("Counted orders by status across {} groups", counts.size());
        return counts;
    }

    public double totalRevenue() {
        double total = streamAll()
                .map(Order::getTotalAmount)
                .reduce(0.0, Double::sum);
        log.info("Computed total order revenue across {} orders: {}", size(), total);
        return total;
    }

    private void logSearchResult(String criterion, int count) {
        if (count == 0) {
            log.warn("No orders found for {}", criterion);
        } else {
            log.info("Found {} orders for {}", count, criterion);
        }
    }
}
