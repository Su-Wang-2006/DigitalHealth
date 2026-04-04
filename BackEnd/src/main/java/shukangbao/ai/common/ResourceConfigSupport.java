package shukangbao.ai.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;

public final class ResourceConfigSupport {

    private ResourceConfigSupport() {
    }

    public static Properties loadProperties(String resourcePath) {
        Properties properties = new Properties();
        try (InputStream inputStream = open(resourcePath)) {
            if (inputStream != null) {
                properties.load(inputStream);
            }
        } catch (IOException ignored) {
        }
        return properties;
    }

    public static InputStream open(String resourcePath) {
        String normalized = normalize(resourcePath);
        return ResourceConfigSupport.class.getClassLoader().getResourceAsStream(normalized);
    }

    public static String readUtf8(String resourcePath) throws IOException {
        try (InputStream inputStream = open(resourcePath)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static String resolveSetting(
            Properties properties,
            String propertyKey,
            String systemPropertyKey,
            String envKey,
            String defaultValue
    ) {
        String systemValue = systemPropertyKey == null ? null : System.getProperty(systemPropertyKey);
        if (isNotBlank(systemValue)) {
            return systemValue.trim();
        }

        String envValue = envKey == null ? null : System.getenv(envKey);
        if (isNotBlank(envValue)) {
            return envValue.trim();
        }

        String propertyValue = properties == null ? null : properties.getProperty(propertyKey);
        if (isNotBlank(propertyValue)) {
            return propertyValue.trim();
        }

        return defaultValue;
    }

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String normalize(String resourcePath) {
        String trimmed = Objects.requireNonNull(resourcePath, "resourcePath").trim();
        return trimmed.startsWith("/") ? trimmed.substring(1) : trimmed;
    }
}
