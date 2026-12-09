package com.dostoevsky.library.filter;

import com.dostoevsky.library.config.SessionService;
import com.dostoevsky.library.dto.ErrorResponse;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.Session;
import com.dostoevsky.library.service.UnauthorizedException;
import com.dostoevsky.library.util.Json;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;

/**
 * Единая точка входа для всех запросов к API.
 *
 * <p>Фильтр делает две вещи, которые обязаны происходить до любого сервлета:</p>
 * <ol>
 *   <li>по заголовку {@code Authorization: Bearer <токен>} находит пользователя
 *       и кладёт его в {@link Session} текущего потока; без действующего токена
 *       закрытые адреса отвечают 401;</li>
 *   <li>превращает исключения в одинаковый JSON {@code {"error": "..."}}
 *       с правильным HTTP-кодом, чтобы клиент всегда получал один формат.</li>
 * </ol>
 *
 * <p>В конце запроса пользователь обязательно удаляется из потока — поток
 * возвращается в пул Tomcat и будет обслуживать чужие запросы.</p>
 */
public class ApiFilter implements Filter {

    /** Имя атрибута запроса, в котором лежит «сырой» токен (нужен для выхода). */
    public static final String TOKEN_ATTRIBUTE = "auth.token";

    /** Адреса, доступные без входа: сам вход, регистрация и проверка логина. */
    private static final Set<String> PUBLIC = Set.of(
            "/api/auth/login",
            "/api/readers/register",
            "/api/readers/login-available");

    private final SessionService sessions;

    public ApiFilter(SessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String token = bearer(req);
        if (token != null) {
            req.setAttribute(TOKEN_ATTRIBUTE, token);
        }
        try {
            sessions.find(token).ifPresent(Session::start);
            if (!isPublic(req) && !Session.isAuthenticated()) {
                throw new UnauthorizedException("Требуется вход: сессия не найдена или истекла");
            }
            chain.doFilter(request, response);
        } catch (LibraryException e) {
            writeError(resp, e.status(), e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Внутренняя ошибка сервера");
        } finally {
            Session.logout();
        }
    }

    /**
     * Адреса, доступные без входа: сам вход, регистрация, проверка логина
     * и картинки обложек (браузер загружает их тегом {@code <img>}, который
     * не умеет прикладывать заголовок с токеном).
     */
    private boolean isPublic(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (PUBLIC.contains(path)) {
            return true;
        }
        return "GET".equalsIgnoreCase(request.getMethod()) && path.startsWith("/api/covers/");
    }

    /** Токен из заголовка Authorization или null. */
    public static String bearer(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null) {
            return null;
        }
        header = header.trim();
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = header.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private void writeError(HttpServletResponse response, int status, String message)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(Json.write(new ErrorResponse(message)));
    }
}
