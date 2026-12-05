package ua.store.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.store.exception.NotFoundException;

public class NotFoundServlet extends HttpServlet {

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) {
        throw new NotFoundException(
                "Endpoint not found: " + req.getRequestURI(),
                "Маршрут не знайдено: " + req.getRequestURI());
    }
}
