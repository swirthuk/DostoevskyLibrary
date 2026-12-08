package com.dostoevsky.library.servlet;

import com.dostoevsky.library.config.SessionService;
import com.dostoevsky.library.dto.LoginRequest;
import com.dostoevsky.library.dto.LoginResponse;
import com.dostoevsky.library.filter.ApiFilter;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.service.AuthService;
import com.dostoevsky.library.service.NotFoundException;
import com.dostoevsky.library.service.Session;
import com.dostoevsky.library.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Вход, выход и «кто я».
 *
 * <pre>
 * POST /api/auth/login   {login, password} → {token, user}
 * POST /api/auth/logout  (заголовок Authorization) → 204
 * GET  /api/auth/me      → пользователь по токену
 * </pre>
 */
public class AuthServlet extends BaseServlet {

    private final AuthService authService = new AuthService();
    private final SessionService sessions;

    public AuthServlet(SessionService sessions) {
        this.sessions = sessions;
    }

    /** Проверка сохранённого входа: клиент при запуске спрашивает «кто я». */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length == 1 && "me".equals(parts[0])) {
            writeJson(response, Session.current());
            return;
        }
        throw new NotFoundException("Неизвестный запрос: GET " + request.getRequestURI());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);

        if (parts.length == 1 && "login".equals(parts[0])) {
            LoginRequest body = readBody(request, LoginRequest.class);
            run(() -> {
                AuthenticatedUser user = authService.login(body.login(), body.password());
                if (user == null) {
                    throw new UnauthorizedException("Неверный логин или пароль");
                }
                String token = sessions.open(user);
                writeJson(response, new LoginResponse(token, user));
            });
            return;
        }

        if (parts.length == 1 && "logout".equals(parts[0])) {
            String token = (String) request.getAttribute(ApiFilter.TOKEN_ATTRIBUTE);
            sessions.close(token);
            noContent(response);
            return;
        }

        throw new NotFoundException("Неизвестный запрос: POST " + request.getRequestURI());
    }
}
