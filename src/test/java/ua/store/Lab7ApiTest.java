package ua.store;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.store.io.ObjectMapperFactory;
import ua.store.model.Customer;
import ua.store.model.Order;
import ua.store.model.OrderStatus;
import ua.store.model.Product;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;
import ua.store.web.ApiError;
import ua.store.web.ApiServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Lab7ApiTest {

    private final ObjectMapper mapper = ObjectMapperFactory.createJsonMapper();
    private ProductRepository productRepo;
    private OrderRepository orderRepo;
    private ApiServer server;
    private HttpClient client;
    private String baseUrl;

    @BeforeEach
    void setUp() throws Exception {
        productRepo = new ProductRepository();
        orderRepo = new OrderRepository();
        productRepo.add(Product.of("PROD-101", "Ноутбук", 30000.0));
        productRepo.add(Product.of("PROD-102", "Мишка", 1200.0));
        productRepo.add(Product.of("PROD-103", "Клавіатура", 3500.0));

        Customer ivan = new Customer("ivan@mail.com", "Іван", "+380501234567");
        orderRepo.add(new Order("ORD-1001", ivan, LocalDate.of(2026, 11, 1), OrderStatus.PAID, 30000.0));

        server = new ApiServer(0, productRepo, orderRepo);
        server.start();
        baseUrl = "http://localhost:" + server.port();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    @DisplayName("Should return 200 and JSON array with UTF-8 charset for GET collection")
    void shouldGetProductsCollection() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products")).GET().build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, res.statusCode());
        String contentType = res.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.contains("application/json"));
        assertTrue(contentType.toLowerCase().contains("charset=utf-8"));
        JsonNode array = mapper.readTree(res.body());
        assertEquals(3, array.size());
    }

    @Test
    @DisplayName("Should return 200 for existing identity and 404 ApiError for missing identity")
    void shouldGetByIdentityAndHandle404() throws Exception {
        HttpResponse<String> ok = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-101")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, ok.statusCode());
        assertEquals("PROD-101", mapper.readTree(ok.body()).get("sku").asText());

        HttpResponse<String> notFound = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-999")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, notFound.statusCode());
        ApiError error = mapper.readValue(notFound.body(), ApiError.class);
        assertEquals(404, error.status());
        assertEquals("Not Found", error.error());
    }

    @Test
    @DisplayName("Should create entity on POST with 201 and Location header retrievable via GET")
    void shouldCreateProductWithLocation() throws Exception {
        String body = """
                { "sku": "PROD-200", "title": "Монітор", "price": 9999.50 }
                """;
        HttpRequest post = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> postRes = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(201, postRes.statusCode());
        String location = postRes.headers().firstValue("Location").orElseThrow();
        assertEquals("/api/products/PROD-200", location);

        HttpResponse<String> getRes = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + location)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, getRes.statusCode());
        assertEquals("Монітор", mapper.readTree(getRes.body()).get("title").asText());
    }

    @Test
    @DisplayName("Should return 400 with all validation violations including custom ValidOrderState")
    void shouldRejectInvalidOrderWithAllViolations() throws Exception {
        int before = orderRepo.size();
        String invalidOrder = """
                {
                  "orderId": "BAD",
                  "customer": {
                    "email": "ivan@mail.com",
                    "name": "Іван",
                    "phone": "+380501234567"
                  },
                  "orderDate": "2026-11-01",
                  "status": "PAID",
                  "totalAmount": 0.0
                }
                """;
        HttpRequest post = HttpRequest.newBuilder(URI.create(baseUrl + "/api/orders"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(invalidOrder, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, res.statusCode());
        ApiError error = mapper.readValue(res.body(), ApiError.class);
        assertEquals(2, error.violations().size());
        assertTrue(error.violations().stream().anyMatch(v -> v.field().equals("orderId")));
        assertTrue(error.violations().stream().anyMatch(v -> v.field().equals("Order")));
        assertEquals(before, orderRepo.size());
    }

    @Test
    @DisplayName("Should return 409 Conflict when posting duplicate identity")
    void shouldReturn409OnDuplicatePost() throws Exception {
        int before = productRepo.size();
        String duplicate = """
                { "sku": "PROD-101", "title": "Дублікат", "price": 500.0 }
                """;
        HttpRequest post = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(duplicate, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(409, res.statusCode());
        assertEquals(before, productRepo.size());
    }

    @Test
    @DisplayName("Should return 400 for malformed JSON request body")
    void shouldReturn400OnMalformedJson() throws Exception {
        HttpRequest post = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{ \"sku\": \"PROD-1\"", StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, res.statusCode());
    }

    @Test
    @DisplayName("Should return 415 when Content-Type is not application/json")
    void shouldReturn415OnTextPlain() throws Exception {
        HttpRequest post = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString("PROD-500,Mouse,500.0", StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = client.send(post, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(415, res.statusCode());
    }

    @Test
    @DisplayName("Should handle PUT for existing, missing, and mismatched identity")
    void shouldHandlePutScenarios() throws Exception {
        String updated = """
                { "sku": "PROD-101", "title": "Ноутбук Pro", "price": 35000.0 }
                """;
        HttpResponse<String> putOk = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-101"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(updated, StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, putOk.statusCode());

        HttpResponse<String> getUpdated = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-101")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals("Ноутбук Pro", mapper.readTree(getUpdated.body()).get("title").asText());

        String missingBody = """
                { "sku": "PROD-888", "title": "Неіснуючий", "price": 100.0 }
                """;
        HttpResponse<String> put404 = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-888"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(missingBody, StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, put404.statusCode());

        HttpResponse<String> put400 = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-101"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(missingBody, StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, put400.statusCode());
    }

    @Test
    @DisplayName("Should delete item with 204 and return 404 afterwards")
    void shouldDeleteAndReturn404After() throws Exception {
        HttpResponse<String> del = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-102")).DELETE().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(204, del.statusCode());

        HttpResponse<String> after = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-102")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, after.statusCode());
    }

    @Test
    @DisplayName("Should return 405 ApiError on unsupported HTTP method and 404 on unknown route")
    void shouldReturn405And404AsApiError() throws Exception {
        HttpResponse<String> method405 = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products")).DELETE().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(405, method405.statusCode());
        assertEquals("Method Not Allowed", mapper.readValue(method405.body(), ApiError.class).error());

        HttpResponse<String> unknown404 = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/unknown")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(404, unknown404.statusCode());
        assertEquals("Not Found", mapper.readValue(unknown404.body(), ApiError.class).error());
    }

    @Test
    @DisplayName("Should sort ASC and DESC symmetrically and return 400 for unknown sort field")
    void shouldSortAscDescAndRejectUnknownSort() throws Exception {
        HttpResponse<String> ascRes = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products?sort=price&order=ASC")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        HttpResponse<String> descRes = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products?sort=price&order=DESC")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, ascRes.statusCode());
        assertEquals(200, descRes.statusCode());

        JsonNode asc = mapper.readTree(ascRes.body());
        JsonNode desc = mapper.readTree(descRes.body());
        assertEquals(asc.get(0).get("sku").asText(), desc.get(2).get("sku").asText());
        assertEquals(asc.get(2).get("sku").asText(), desc.get(0).get("sku").asText());

        HttpResponse<String> badSort = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products?sort=unknown")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, badSort.statusCode());
    }

    @Test
    @DisplayName("Should filter by price range, paginate results, and expose stats endpoint")
    void shouldFilterPaginateAndReturnStats() throws Exception {
        HttpResponse<String> filtered = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products?minPrice=1000&maxPrice=5000&sort=price&limit=1&offset=1")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, filtered.statusCode());
        JsonNode arr = mapper.readTree(filtered.body());
        assertEquals(1, arr.size());
        assertEquals("PROD-103", arr.get(0).get("sku").asText());

        HttpResponse<String> stats = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/orders/stats")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, stats.statusCode());
        assertEquals(1, mapper.readTree(stats.body()).get("count").asInt());
    }

    @Test
    @DisplayName("Should preserve Ukrainian UTF-8 text on POST and subsequent GET")
    void shouldPreserveCyrillicText() throws Exception {
        String ukrainianJson = """
                { "sku": "PROD-777", "title": "Кавоварка Філіпс Київ", "price": 7500.0 }
                """;
        HttpResponse<String> post = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(ukrainianJson, StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(201, post.statusCode());

        HttpResponse<String> get = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/products/PROD-777")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, get.statusCode());
        assertEquals("Кавоварка Філіпс Київ", mapper.readTree(get.body()).get("title").asText());
    }

    @Test
    @DisplayName("Should allow exactly one 201 and 409 for concurrent duplicate POSTs")
    void shouldHandleConcurrentDuplicatePostsSafely() throws Exception {
        int threads = 8;
        int initialSize = productRepo.size();
        String body = """
                { "sku": "PROD-555", "title": "Паралельний товар", "price": 1500.0 }
                """;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> {
                    HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/products"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                            .build();
                    return client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode();
                });
            }
            List<Future<Integer>> futures = pool.invokeAll(tasks);
            int created = 0;
            int conflict = 0;
            for (Future<Integer> future : futures) {
                int code = future.get();
                if (code == 201) {
                    created++;
                } else if (code == 409) {
                    conflict++;
                }
            }
            assertEquals(1, created);
            assertEquals(threads - 1, conflict);
            assertEquals(initialSize + 1, productRepo.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
