package com.dostoevsky.library.servlet;

import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.util.Json;
import com.google.gson.JsonParseException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;

/**
 * Общие для всех сервлетов действия: отдать JSON, прочитать тело запроса,
 * разобрать адрес на части и выполнить действие, у которого могут быть
 * проверяемые исключения (SQLException из DAO).
 */
public abstract class BaseServlet extends HttpServlet {

    /** Действие внутри сервлета: может бросить любое исключение. */
    @FunctionalInterface
    protected interface Action {
        void run() throws Exception;
    }

    protected void writeJson(HttpServletResponse response, Object body) throws IOException {
        writeJson(response, HttpServletResponse.SC_OK, body);
    }

    protected void writeJson(HttpServletResponse response, int status, Object body)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(Json.write(body));
    }

    protected void noContent(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    /** Читает тело запроса как JSON указанного класса. */
    protected <T> T readBody(HttpServletRequest request, Class<T> type) throws IOException {
        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (body.isBlank()) {
            throw new LibraryException("Тело запроса пустое");
        }
        try {
            T value = Json.read(body, type);
            if (value == null) {
                throw new LibraryException("Тело запроса пустое");
            }
            return value;
        } catch (JsonParseException e) {
            throw new LibraryException("Некорректный JSON в запросе: " + e.getMessage());
        }
    }

    /** Части адреса после шаблона сервлета: /api/loans/12/return → ["12", "return"]. */
    protected static String[] parts(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.isBlank()) {
            return new String[0];
        }
        return Arrays.stream(path.split("/"))
                .filter(part -> !part.isEmpty())
                .toArray(String[]::new);
    }

    protected static int number(String value, String what) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new LibraryException("Некорректный " + what + ": " + value);
        }
    }

    /** Дата из строки вида 2026-12-08; ошибка понятным текстом, а не 500. */
    protected static LocalDate date(String value, String what) {
        try {
            return LocalDate.parse(value);
        } catch (RuntimeException e) {
            throw new LibraryException("Некорректная " + what + ": " + value);
        }
    }

    /**
     * Выполняет действие и «пропускает» наверх проверяемые исключения,
     * которые сервлет не должен обрабатывать сам: их превратит в JSON фильтр.
     */
    protected void run(Action action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
