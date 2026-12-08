package com.dostoevsky.library.servlet;

import com.dostoevsky.library.dto.StatusRequest;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.service.BookService;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Экземпляры книг (конкретные физические тома с инвентарным номером).
 *
 * <pre>
 * GET    /api/copies?isbn=…      — все или только у одной книги
 * POST   /api/copies             — добавить (библиотекарь)
 * PUT    /api/copies/{id}/status — сменить статус (библиотекарь)
 * DELETE /api/copies/{id}        — удалить (библиотекарь)
 * </pre>
 */
public class CopyServlet extends BaseServlet {

    private final CatalogService catalog = new CatalogService();
    private final BookService books = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String isbn = request.getParameter("isbn");
        run(() -> writeJson(response, isbn == null || isbn.isBlank()
                ? catalog.getAllCopies()
                : catalog.getCopiesOf(isbn)));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        BookCopy copy = readBody(request, BookCopy.class);
        run(() -> {
            books.addCopy(copy);
            writeJson(response, HttpServletResponse.SC_CREATED, copy);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 2 || !"status".equals(parts[1])) {
            throw new NotFoundException("Неизвестный запрос: PUT " + request.getRequestURI());
        }
        int copyId = number(parts[0], "идентификатор экземпляра");
        StatusRequest body = readBody(request, StatusRequest.class);
        run(() -> {
            books.changeCopyStatus(copyId, body.status());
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
        int copyId = number(parts[0], "идентификатор экземпляра");
        run(() -> {
            books.deleteCopy(copyId);
            noContent(response);
        });
    }
}
