package ua.store.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Properties;

public class AppConfig {

    private final Properties properties;

    public AppConfig(Properties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("Properties must not be null");
        }
        this.properties = properties;
    }

    public static AppConfig fromResource(String resourceName) throws IOException {
        Properties props = new Properties();
        try (InputStream stream = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (stream == null) {
                throw new IOException("Configuration resource not found: " + resourceName);
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        return new AppConfig(props);
    }

    public String getRequiredProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required configuration key: " + key);
        }
        return value.trim();
    }

    public Path getRequiredPath(String key) {
        return Path.of(getRequiredProperty(key));
    }

    public int getRequiredInt(String key) {
        String value = getRequiredProperty(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Configuration key '" + key + "' must be an integer, got: " + value, e);
        }
    }
}
