package com.dostoevsky.library.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Настройки подключения к MySQL.
 *
 * <p>Пароль и адрес БД не хранятся в исходном коде. Значения ищутся по приоритету:</p>
 * <ol>
 *   <li>параметры JVM ({@code -Ddb.url=...});</li>
 *   <li>переменные окружения ({@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD});</li>
 *   <li>файл {@code application.properties} в classpath (не попадает в Git);</li>
 *   <li>значения по умолчанию для локальной разработки.</li>
 * </ol>
 */
public final class DatabaseConfig {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/dostoevsky_library"
                    + "?useUnicode=true&characterEncoding=UTF-8&connectionCollation=utf8mb4_unicode_ci";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private static final Properties FILE = loadFile();

    private DatabaseConfig() {
    }

    public static String getUrl() {
        return resolve("db.url", "DB_URL", DEFAULT_URL);
    }

    public static String getUser() {
        return resolve("db.user", "DB_USER", DEFAULT_USER);
    }

    public static String getPassword() {
        return resolve("db.password", "DB_PASSWORD", DEFAULT_PASSWORD);
    }

    private static String resolve(String propertyKey, String envKey, String fallback) {
        String value = System.getProperty(propertyKey);
        if (isBlank(value)) {
            value = System.getenv(envKey);
        }
        if (isBlank(value)) {
            value = FILE.getProperty(propertyKey);
        }
        return isBlank(value) ? fallback : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static Properties loadFile() {
        Properties props = new Properties();
        try (InputStream is = DatabaseConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (is != null) {
                // properties читаются как ISO-8859-1, поэтому кириллице в файле не место,
                // но значения собираются из UTF-8-безопасных символов (URL, логин, пароль).
                props.load(is);
            }
        } catch (IOException e) {
            System.err.println("Не удалось прочитать application.properties: " + e.getMessage());
        }
        return props;
    }
}
