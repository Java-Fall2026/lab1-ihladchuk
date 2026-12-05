package ua.store.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.store.exception.ApiException;
import ua.store.exception.DuplicateIdentityException;

import java.io.IOException;
import java.util.List;

public class ErrorHandlingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingFilter.class);

    private final JsonSupport json;

    public ErrorHandlingFilter(JsonSupport json) {
        if (json == null) {
            throw new IllegalArgumentException("JsonSupport must not be null");
        }
        this.json = json;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpRes = (HttpServletResponse) response;
        String path = httpReq.getRequestURI();

        try {
            chain.doFilter(request, response);
        } catch (ApiException e) {
            json.write(httpRes, e.getStatus(),
                    new ApiError(e.getStatus(), e.getError(), e.getUserMessage(), path, e.getViolations()));
        } catch (DuplicateIdentityException e) {
            json.write(httpRes, HttpServletResponse.SC_CONFLICT,
                    new ApiError(409, "Conflict", "Об'єкт з таким ідентифікатором вже існує", path, List.of()));
        } catch (IllegalArgumentException e) {
            json.write(httpRes, HttpServletResponse.SC_BAD_REQUEST,
                    new ApiError(400, "Bad Request", "Некоректний запит або параметр", path, List.of()));
        } catch (Throwable t) {
            log.error("Unhandled error on {} {}", httpReq.getMethod(), path, t);
            json.write(httpRes, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    new ApiError(500, "Internal Server Error", "Внутрішня помилка сервера", path, List.of()));
        }
    }
}
