package com.dostoevsky.library.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Настройки сервера: порт, каталог обложек, файл сессий.
 *
 * <p>Значения ищутся по приоритету: параметр JVM ({@code -Dserver.port=9090}),
 * переменная окружения ({@code SERVER_PORT}), файл {@code application.properties}
 * в classpath, значение по умолчанию.</p>
 */
public final class AppConfig {

    private static final Properties FILE = loadFile();

    private AppConfig() {
    }

    /** Порт HTTP-сервера. */
    public static int port() {
        return Integer.parseInt(resolve("server.port", "SERVER_PORT", "8080"));
    }

    /** Каталог с файлами обложек (относительно каталога запуска сервера). */
    public static Path coversDir() {
        return Paths.get(resolve("covers.dir", "COVERS_DIR", "covers"));
    }

    /** Каталог сайта: HTML, CSS, JavaScript и шрифты. */
    public static Path webDir() {
        return Paths.get(resolve("web.dir", "WEB_DIR", "web"));
    }

    /** Файл, в котором хранятся действующие токены сессий. */
    public static Path sessionsFile() {
        return Paths.get(resolve("sessions.file", "SESSIONS_FILE", "sessions.properties"));
    }

    /** Сколько дней живёт токен. */
    public static int sessionDays() {
        return Integer.parseInt(resolve("session.days", "SESSION_DAYS", "14"));
    }

    private static String resolve(String propertyKey, String envKey, String fallback) {
        String value = System.getProperty(propertyKey);
        if (isBlank(value)) {
            value = System.getenv(envKey);
        }
        if (isBlank(value)) {
            value = FILE.getProperty(propertyKey);
        }
        return isBlank(value) ? fallback : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static Properties loadFile() {
        Properties props = new Properties();
        try (InputStream is = AppConfig.class.getClassLoader()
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
