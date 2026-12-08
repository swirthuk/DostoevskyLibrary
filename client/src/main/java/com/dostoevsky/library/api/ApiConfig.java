package com.dostoevsky.library.api;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Адрес сервера, к которому обращается клиент.
 *
 * <p>По умолчанию {@code http://127.0.0.1:8080/api}. Значение можно изменить
 * в {@code application.properties} (src/main/resources), параметром JVM
 * {@code -Dapi.baseUrl=...} или переменной окружения {@code API_BASE_URL}.</p>
 */
public final class ApiConfig {

    public static final String DEFAULT_URL = "http://127.0.0.1:8080/api";

    private static final Properties FILE = loadFile();

    private ApiConfig() {
    }

    public static String baseUrl() {
        String value = System.getProperty("api.baseUrl");
        if (isBlank(value)) {
            value = System.getenv("API_BASE_URL");
        }
        if (isBlank(value)) {
            value = FILE.getProperty("api.baseUrl");
        }
        if (isBlank(value)) {
            value = DEFAULT_URL;
        }
        value = value.trim();
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static Properties loadFile() {
        Properties props = new Properties();
        try (InputStream is = ApiConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException e) {
            System.err.println("Не удалось прочитать application.properties: " + e.getMessage());
        }
        return props;
    }
}
