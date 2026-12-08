package com.dostoevsky.library.servlet;

import com.dostoevsky.library.dto.AvailabilityResponse;
import com.dostoevsky.library.dto.RegisterRequest;
import com.dostoevsky.library.dto.ReaderUpdateRequest;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.service.AuthService;
import com.dostoevsky.library.service.NotFoundException;
import com.dostoevsky.library.service.ReaderService;
import com.dostoevsky.library.service.Session;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Читатели.
 *
 * <pre>
 * GET  /api/readers?login=…      — свободен ли логин (без входа)
 * GET  /api/readers              — список (библиотекарь)
 * POST /api/readers/register     — самостоятельная регистрация (без входа)
 * POST /api/readers              — создать читателя (библиотекарь)
 * PUT  /api/readers/{id}         — изменить (библиотекарь)
 * </pre>
 *
 * <p>Хэш пароля никогда не попадает в ответ: он обнуляется перед отправкой.</p>
 */
public class ReaderServlet extends BaseServlet {

    private final ReaderService readers = new ReaderService();
    private final AuthService auth = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String login = request.getParameter("login");
        if (login != null) {
            run(() -> writeJson(response,
                    new AvailabilityResponse(auth.isLoginAvailable(login))));
            return;
        }

        Session.requireLibrarian();
        run(() -> writeJson(response, readers.getAllReaders().stream()
                .map(ReaderServlet::withoutPassword)
                .toList()));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        RegisterRequest body = readBody(request, RegisterRequest.class);

        if (parts.length == 1 && "register".equals(parts[0])) {
            // самостоятельная регистрация с экрана входа
            run(() -> {
                readers.registerReader(body.reader(), body.password());
                writeJson(response, HttpServletResponse.SC_CREATED,
                        withoutPassword(body.reader()));
            });
            return;
        }

        if (parts.length == 0) {
            Session.requireLibrarian();
            run(() -> {
                readers.registerReader(body.reader(), body.password());
                writeJson(response, HttpServletResponse.SC_CREATED,
                        withoutPassword(body.reader()));
            });
            return;
        }

        throw new NotFoundException("Неизвестный запрос: POST " + request.getRequestURI());
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: PUT " + request.getRequestURI());
        }
        Session.requireLibrarian();

        int readerId = number(parts[0], "идентификатор читателя");
        ReaderUpdateRequest body = readBody(request, ReaderUpdateRequest.class);

        run(() -> {
            Reader existing = readers.getReaderById(readerId);
            if (existing == null) {
                throw new NotFoundException("Читатель не найден");
            }
            Reader reader = body.reader();
            reader.setReaderId(readerId);
            if (body.newPassword() == null || body.newPassword().isBlank()) {
                // пароль не менялся — сохраняем прежний хэш
                reader.setPasswordHash(existing.getPasswordHash());
            }
            readers.updateReader(reader, body.newPassword());
            writeJson(response, withoutPassword(reader));
        });
    }

    private static Reader withoutPassword(Reader reader) {
        reader.setPasswordHash(null);
        return reader;
    }
}
