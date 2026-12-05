package ua.store.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.store.exception.BadRequestException;
import ua.store.exception.MethodNotAllowedException;
import ua.store.exception.NotFoundException;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.repository.OrderRepository;
import ua.store.repository.SortOrder;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class OrderServlet extends HttpServlet {

    public record OrderStats(int count, double totalRevenue, Map<OrderStatus, Long> countByStatus) {
    }

    private static final Map<String, Comparator<Order>> SORT_COMPARATORS = Map.of(
            "orderId", Comparator.comparing(Order::getOrderId),
            "orderDate", Comparator.comparing(Order::getOrderDate),
            "totalAmount", Comparator.comparingDouble(Order::getTotalAmount),
            "status", Comparator.comparing(Order::getStatus)
    );

    private static final Set<String> ALLOWED_PARAMS = Set.of(
            "customerEmail", "status", "minAmount", "fromDate", "toDate", "sort", "order", "limit", "offset");

    private final OrderRepository repository;
    private final JsonSupport json;

    public OrderServlet(OrderRepository repository, JsonSupport json) {
        if (repository == null || json == null) {
            throw new IllegalArgumentException("Repository and JsonSupport must not be null");
        }
        this.repository = repository;
        this.json = json;
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String method = req.getMethod();
        if ("GET".equals(method) || "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)) {
            super.service(req, resp);
        } else {
            throw new MethodNotAllowedException("Method not allowed: " + method);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        switch (target.kind()) {
            case STATS -> json.write(
                    resp,
                    HttpServletResponse.SC_OK,
                    new OrderStats(repository.size(), repository.totalRevenue(), repository.countByStatus()));
            case ITEM -> {
                Order order = repository.findByIdentity(target.id())
                        .orElseThrow(() -> new NotFoundException(
                                "Order not found: " + target.id(),
                                "Замовлення не знайдено: " + target.id()));
                json.write(resp, HttpServletResponse.SC_OK, order);
            }
            case COLLECTION -> {
                RequestHelper.ensureAllowedParams(req, ALLOWED_PARAMS);
                String email = req.getParameter("customerEmail");
                OrderStatus status = parseStatus(req.getParameter("status"));
                Double minAmount = RequestHelper.parseOptionalDouble(req.getParameter("minAmount"), "minAmount", 0.0);
                LocalDate fromDate = RequestHelper.parseOptionalDate(req.getParameter("fromDate"), "fromDate");
                LocalDate toDate = RequestHelper.parseOptionalDate(req.getParameter("toDate"), "toDate");
                if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
                    throw new BadRequestException(
                            "fromDate must not be after toDate",
                            "Початкова дата не може бути пізнішою за кінцеву");
                }
                String sort = req.getParameter("sort");
                String orderParam = req.getParameter("order");
                SortOrder sortOrder = RequestHelper.parseSortOrder(orderParam);
                Comparator<Order> comparator = RequestHelper.resolveComparator(
                        sort, sortOrder, SORT_COMPARATORS, Comparator.comparing(Order::getOrderId));
                Integer limit = RequestHelper.parseOptionalInt(req.getParameter("limit"), "limit", 1);
                Integer offset = RequestHelper.parseOptionalInt(req.getParameter("offset"), "offset", 0);

                List<Order> base;
                boolean hasExplicitSort = (sort != null && !sort.isBlank()) || (orderParam != null && !orderParam.isBlank());
                if (hasExplicitSort) {
                    base = repository.findAllSorted(comparator);
                } else if (email != null && !email.isBlank()) {
                    base = repository.findByCustomerEmail(email);
                } else if (fromDate != null && toDate != null) {
                    base = repository.findByDateRange(fromDate, toDate);
                } else if (status != null && minAmount != null) {
                    base = repository.findByStatusAndMinAmount(status, minAmount);
                } else {
                    base = repository.findAll();
                }

                String normalizedEmail = email == null || email.isBlank()
                        ? null
                        : email.trim().toLowerCase(Locale.ROOT);
                List<Order> filtered = base.stream()
                        .filter(o -> normalizedEmail == null || o.getCustomer().email().equals(normalizedEmail))
                        .filter(o -> status == null || o.getStatus() == status)
                        .filter(o -> minAmount == null || o.getTotalAmount() >= minAmount)
                        .filter(o -> fromDate == null || !o.getOrderDate().isBefore(fromDate))
                        .filter(o -> toDate == null || !o.getOrderDate().isAfter(toDate))
                        .toList();

                json.write(resp, HttpServletResponse.SC_OK, RequestHelper.paginate(filtered, offset, limit));
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        if (target.kind() != RequestHelper.TargetKind.COLLECTION) {
            throw new MethodNotAllowedException("POST is not allowed for " + req.getRequestURI());
        }
        Order order = json.readValid(req, Order.class);
        repository.add(order);
        String id = repository.identityOf(order);
        resp.setHeader("Location", req.getContextPath() + req.getServletPath() + "/"
                + RequestHelper.encodePathSegment(id));
        json.write(resp, HttpServletResponse.SC_CREATED, order);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        if (target.kind() != RequestHelper.TargetKind.ITEM) {
            throw new MethodNotAllowedException("PUT is not allowed for " + req.getRequestURI());
        }
        Order order = json.readValid(req, Order.class);
        String bodyId = repository.identityOf(order);
        if (!target.id().equals(bodyId)) {
            throw new BadRequestException(
                    "Path orderId '" + target.id() + "' does not match body orderId '" + bodyId + "'",
                    "Ідентифікатор замовлення у шляху не збігається з тілом запиту");
        }
        if (!repository.replace(order)) {
            throw new NotFoundException(
                    "Order not found: " + target.id(),
                    "Замовлення не знайдено: " + target.id());
        }
        json.write(resp, HttpServletResponse.SC_OK, order);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        if (target.kind() != RequestHelper.TargetKind.ITEM) {
            throw new MethodNotAllowedException("DELETE is not allowed for " + req.getRequestURI());
        }
        if (!repository.removeByIdentity(target.id())) {
            throw new NotFoundException(
                    "Order not found: " + target.id(),
                    "Замовлення не знайдено: " + target.id());
        }
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    private static OrderStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return OrderStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Unknown order status: " + raw,
                    "Невідомий статус замовлення: " + raw);
        }
    }
}
