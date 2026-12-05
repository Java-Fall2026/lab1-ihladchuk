package ua.store.web;

import jakarta.servlet.http.HttpServletRequest;
import ua.store.exception.BadRequestException;
import ua.store.exception.NotFoundException;
import ua.store.repository.SortOrder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class RequestHelper {

    public enum TargetKind {
        COLLECTION,
        STATS,
        ITEM
    }

    public record RouteTarget(TargetKind kind, String id) {
    }

    private RequestHelper() {
    }

    public static RouteTarget parseTarget(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.isEmpty() || "/".equals(pathInfo)) {
            return new RouteTarget(TargetKind.COLLECTION, null);
        }
        if ("/stats".equals(pathInfo)) {
            return new RouteTarget(TargetKind.STATS, null);
        }
        String id = pathInfo.substring(1);
        if (id.isEmpty() || id.contains("/")) {
            throw new NotFoundException(
                    "Endpoint not found: " + req.getRequestURI(),
                    "Ресурс не знайдено");
        }
        return new RouteTarget(TargetKind.ITEM, id);
    }

    public static void ensureAllowedParams(HttpServletRequest req, Set<String> allowedParams) {
        Enumeration<String> names = req.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (!allowedParams.contains(name)) {
                throw new BadRequestException(
                        "Unknown query parameter: " + name,
                        "Невідомий параметр запиту: " + name);
            }
        }
    }

    public static SortOrder parseSortOrder(String raw) {
        if (raw == null || raw.isBlank()) {
            return SortOrder.ASC;
        }
        try {
            return SortOrder.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Invalid sort order: " + raw,
                    "Невірне значення параметра order: " + raw + " (допустимо ASC або DESC)");
        }
    }

    public static <T> Comparator<T> resolveComparator(
            String sortParam,
            SortOrder order,
            Map<String, Comparator<T>> comparators,
            Comparator<T> defaultComparator) {
        if (sortParam == null || sortParam.isBlank()) {
            if (defaultComparator == null) {
                return null;
            }
            return order == SortOrder.DESC ? defaultComparator.reversed() : defaultComparator;
        }
        Comparator<T> comparator = comparators.get(sortParam.trim());
        if (comparator == null) {
            throw new BadRequestException(
                    "Unknown sort field: " + sortParam,
                    "Невідоме поле сортування: " + sortParam);
        }
        return order == SortOrder.DESC ? comparator.reversed() : comparator;
    }

    public static Integer parseOptionalInt(String raw, String name, int min) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < min) {
                throw new BadRequestException(
                        "Parameter " + name + " must be >= " + min + ", got: " + value,
                        "Параметр " + name + " повинен бути не меншим за " + min);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BadRequestException(
                    "Parameter " + name + " must be an integer, got: " + raw,
                    "Параметр " + name + " повинен бути цілим числом");
        }
    }

    public static Double parseOptionalDouble(String raw, String name, double min) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            double value = Double.parseDouble(raw.trim());
            if (!Double.isFinite(value) || value < min) {
                throw new BadRequestException(
                        "Parameter " + name + " must be >= " + min + ", got: " + raw,
                        "Параметр " + name + " повинен бути не меншим за " + min);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BadRequestException(
                    "Parameter " + name + " must be a number, got: " + raw,
                    "Параметр " + name + " повинен бути числом");
        }
    }

    public static LocalDate parseOptionalDate(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new BadRequestException(
                    "Parameter " + name + " must be ISO date (YYYY-MM-DD), got: " + raw,
                    "Параметр " + name + " повинен мати формат дати YYYY-MM-DD");
        }
    }

    public static <T> List<T> paginate(List<T> items, Integer offset, Integer limit) {
        Stream<T> stream = items.stream();
        if (offset != null) {
            stream = stream.skip(offset);
        }
        if (limit != null) {
            stream = stream.limit(limit);
        }
        return stream.toList();
    }

    public static String encodePathSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
