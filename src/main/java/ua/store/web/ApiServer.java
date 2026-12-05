package ua.store.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import ua.store.io.ObjectMapperFactory;
import ua.store.repository.OrderRepository;
import ua.store.repository.ProductRepository;

import java.util.EnumSet;

public class ApiServer {

    private final Server server;
    private final ValidatorFactory validatorFactory;

    public ApiServer(int port, ProductRepository products, OrderRepository orders) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535, got: " + port);
        }
        if (products == null || orders == null) {
            throw new IllegalArgumentException("Repositories must not be null");
        }

        ObjectMapper mapper = ObjectMapperFactory.createJsonMapper();
        this.validatorFactory = Validation.buildDefaultValidatorFactory();
        JsonSupport jsonSupport = new JsonSupport(mapper, validatorFactory.getValidator());

        this.server = new Server(port);
        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath("/");

        EnumSet<DispatcherType> dispatches = EnumSet.of(DispatcherType.REQUEST);
        context.addFilter(new FilterHolder(new RequestLoggingFilter()), "/*", dispatches);
        context.addFilter(new FilterHolder(new ErrorHandlingFilter(jsonSupport)), "/*", dispatches);

        context.addServlet(new ServletHolder(new ProductServlet(products, jsonSupport)), "/api/products/*");
        context.addServlet(new ServletHolder(new OrderServlet(orders, jsonSupport)), "/api/orders/*");
        context.addServlet(new ServletHolder(new NotFoundServlet()), "/");

        this.server.setHandler(context);
    }

    public void start() throws Exception {
        server.start();
    }

    public void stop() throws Exception {
        try {
            server.stop();
        } finally {
            validatorFactory.close();
        }
    }

    public int port() {
        ServerConnector connector = (ServerConnector) server.getConnectors()[0];
        return connector.getLocalPort();
    }
}
