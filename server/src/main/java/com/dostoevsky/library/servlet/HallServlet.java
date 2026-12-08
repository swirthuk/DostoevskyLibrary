package com.dostoevsky.library.servlet;

import com.dostoevsky.library.dto.NameRequest;
import com.dostoevsky.library.service.HallService;
import com.dostoevsky.library.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Залы библиотеки (место выдачи и возврата).
 *
 * <pre>
 * GET    /api/halls        — список
 * POST   /api/halls        — добавить {name}  (библиотекарь)
 * PUT    /api/halls/{id}   — переименовать {name}  (библиотекарь)
 * DELETE /api/halls/{id}   — удалить  (библиотекарь)
 * </pre>
 */
public class HallServlet extends BaseServlet {

    private final HallService halls = new HallService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        run(() -> writeJson(response, halls.getAllHalls()));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        NameRequest body = readBody(request, NameRequest.class);
        run(() -> {
            halls.addHall(body.name());
            noContent(response);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: PUT " + request.getRequestURI());
        }
        int hallId = number(parts[0], "идентификатор зала");
        NameRequest body = readBody(request, NameRequest.class);
        run(() -> {
            halls.renameHall(hallId, body.name());
            noContent(response);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: DELETE " + request.getRequestURI());
        }
        int hallId = number(parts[0], "идентификатор зала");
        run(() -> {
            halls.deleteHall(hallId);
            noContent(response);
        });
    }
}
