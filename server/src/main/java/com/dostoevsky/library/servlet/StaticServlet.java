package com.dostoevsky.library.servlet;

import com.dostoevsky.library.config.AppConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Отдаёт браузеру файлы сайта из каталога {@code web}.
 *
 * <p>Сервлет заменяет «раздачу статики» обычного веб-сервера: на запрос
 * {@code GET /} возвращает {@code web/index.html}, на {@code GET /css/app.css}
 * — файл стилей и так далее. Так сайт и API живут на одном адресе
 * ({@code http://localhost:8080}), и браузеру не нужен CORS.</p>
 *
 * <p>Безопасность: путь собирается только внутри каталога {@code web},
 * «выйти» из него через {@code ../} нельзя.</p>
 */
public class StaticServlet extends BaseServlet {

    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"),
            Map.entry("json", "application/json; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("webp", "image/webp"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("ttf", "font/ttf"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("txt", "text/plain; charset=utf-8"));

    private final Path root = AppConfig.webDir().toAbsolutePath().normalize();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        // Сервлет отображается на "/", поэтому путь запроса лежит в servletPath
        // (для отображений вида /api/* он был бы в pathInfo).
        String path = request.getServletPath();
        if (request.getPathInfo() != null) {
            path += request.getPathInfo();
        }
        if (path == null || path.isEmpty() || "/".equals(path)) {
            path = "/index.html";
        } else if ("/app".equals(path) || "/app/".equals(path)) {
            path = "/app.html";
        }

        Path file;
        try {
            file = root.resolve(path.substring(1)).normalize();
        } catch (InvalidPathException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Некорректный путь");
            return;
        }

        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Файл не найден: " + path);
            return;
        }

        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(contentType(file));
        // при разработке удобнее видеть свежие файлы, а не кэш браузера
        response.setHeader("Cache-Control", "no-cache");
        response.setContentLengthLong(Files.size(file));
        try (InputStream in = Files.newInputStream(file)) {
            in.transferTo(response.getOutputStream());
        }
    }

    private String contentType(Path file) {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase();
        return CONTENT_TYPES.getOrDefault(extension, "application/octet-stream");
    }
}
