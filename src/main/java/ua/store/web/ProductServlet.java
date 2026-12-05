package ua.store.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.store.exception.BadRequestException;
import ua.store.exception.MethodNotAllowedException;
import ua.store.exception.NotFoundException;
import ua.store.model.Product;
import ua.store.repository.ProductRepository;
import ua.store.repository.SortOrder;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ProductServlet extends HttpServlet {

    public record ProductStats(int count, double totalCatalogPrice, double averagePrice) {
    }

    private static final Map<String, Comparator<Product>> SORT_COMPARATORS = Map.of(
            "sku", Comparator.comparing(Product::getSku),
            "title", Comparator.comparing(Product::getTitle, String.CASE_INSENSITIVE_ORDER),
            "price", Comparator.comparingDouble(Product::getPrice)
    );

    private static final Set<String> ALLOWED_PARAMS =
            Set.of("title", "minPrice", "maxPrice", "sort", "order", "limit", "offset");

    private final ProductRepository repository;
    private final JsonSupport json;

    public ProductServlet(ProductRepository repository, JsonSupport json) {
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
            case STATS -> {
                int count = repository.size();
                double total = repository.totalCatalogPrice();
                double avg = count == 0 ? 0.0 : total / count;
                json.write(resp, HttpServletResponse.SC_OK, new ProductStats(count, total, avg));
            }
            case ITEM -> {
                Product product = repository.findByIdentity(target.id())
                        .orElseThrow(() -> new NotFoundException(
                                "Product not found: " + target.id(),
                                "Товар із таким артикулом не знайдено: " + target.id()));
                json.write(resp, HttpServletResponse.SC_OK, product);
            }
            case COLLECTION -> {
                RequestHelper.ensureAllowedParams(req, ALLOWED_PARAMS);
                String title = req.getParameter("title");
                Double minPrice = RequestHelper.parseOptionalDouble(req.getParameter("minPrice"), "minPrice", 0.0);
                Double maxPrice = RequestHelper.parseOptionalDouble(req.getParameter("maxPrice"), "maxPrice", 0.0);
                if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
                    throw new BadRequestException(
                            "minPrice must not exceed maxPrice",
                            "Мінімальна ціна не може перевищувати максимальну");
                }
                String sort = req.getParameter("sort");
                String orderParam = req.getParameter("order");
                SortOrder order = RequestHelper.parseSortOrder(orderParam);
                Comparator<Product> comparator = RequestHelper.resolveComparator(
                        sort, order, SORT_COMPARATORS, Comparator.comparing(Product::getSku));
                Integer limit = RequestHelper.parseOptionalInt(req.getParameter("limit"), "limit", 1);
                Integer offset = RequestHelper.parseOptionalInt(req.getParameter("offset"), "offset", 0);

                List<Product> base;
                boolean hasExplicitSort = (sort != null && !sort.isBlank()) || (orderParam != null && !orderParam.isBlank());
                if (hasExplicitSort) {
                    base = repository.findAllSorted(comparator);
                } else if (title != null && !title.isBlank()) {
                    base = repository.findByTitleContains(title);
                } else if (minPrice != null || maxPrice != null) {
                    double min = minPrice != null ? minPrice : 0.0;
                    double max = maxPrice != null ? maxPrice : Double.MAX_VALUE;
                    base = repository.findByPriceRange(min, max);
                } else {
                    base = repository.findAll();
                }

                String normalizedTitle = title == null || title.isBlank()
                        ? null
                        : title.trim().toLowerCase(Locale.ROOT);
                List<Product> filtered = base.stream()
                        .filter(p -> normalizedTitle == null
                                || p.getTitle().toLowerCase(Locale.ROOT).contains(normalizedTitle))
                        .filter(p -> minPrice == null || p.getPrice() >= minPrice)
                        .filter(p -> maxPrice == null || p.getPrice() <= maxPrice)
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
        Product product = json.readValid(req, Product.class);
        repository.add(product);
        String id = repository.identityOf(product);
        resp.setHeader("Location", req.getContextPath() + req.getServletPath() + "/"
                + RequestHelper.encodePathSegment(id));
        json.write(resp, HttpServletResponse.SC_CREATED, product);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        if (target.kind() != RequestHelper.TargetKind.ITEM) {
            throw new MethodNotAllowedException("PUT is not allowed for " + req.getRequestURI());
        }
        Product product = json.readValid(req, Product.class);
        String bodyId = repository.identityOf(product);
        if (!target.id().equals(bodyId)) {
            throw new BadRequestException(
                    "Path SKU '" + target.id() + "' does not match body SKU '" + bodyId + "'",
                    "Артикул у шляху не збігається з артикулом у тілі запиту");
        }
        if (!repository.replace(product)) {
            throw new NotFoundException(
                    "Product not found: " + target.id(),
                    "Товар із таким артикулом не знайдено: " + target.id());
        }
        json.write(resp, HttpServletResponse.SC_OK, product);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RequestHelper.RouteTarget target = RequestHelper.parseTarget(req);
        if (target.kind() != RequestHelper.TargetKind.ITEM) {
            throw new MethodNotAllowedException("DELETE is not allowed for " + req.getRequestURI());
        }
        if (!repository.removeByIdentity(target.id())) {
            throw new NotFoundException(
                    "Product not found: " + target.id(),
                    "Товар із таким артикулом не знайдено: " + target.id());
        }
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
