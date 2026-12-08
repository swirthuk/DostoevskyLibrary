package com.dostoevsky.library.servlet;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.service.BookService;
import com.dostoevsky.library.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Каталог книг.
 *
 * <pre>
 * GET    /api/books          — все книги
 * GET    /api/books/{isbn}   — одна книга
 * POST   /api/books          — добавить (библиотекарь)
 * PUT    /api/books/{isbn}   — изменить (библиотекарь)
 * DELETE /api/books/{isbn}   — удалить (библиотекарь)
 * </pre>
 */
public class BookServlet extends BaseServlet {

    private final BookService books = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);

        if (parts.length == 0) {
            run(() -> writeJson(response, books.getAllBooks()));
            return;
        }

        if (parts.length == 1) {
            String isbn = BookService.normalizeIsbn(parts[0]);
            run(() -> {
                Book book = books.getBook(isbn);
                if (book == null) {
                    throw new NotFoundException("Книга с ISBN " + isbn + " не найдена");
                }
                writeJson(response, book);
            });
            return;
        }

        throw new NotFoundException("Неизвестный запрос: GET " + request.getRequestURI());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Book book = readBody(request, Book.class);
        run(() -> {
            books.addBook(book);
            writeJson(response, HttpServletResponse.SC_CREATED, book);
        });
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: PUT " + request.getRequestURI());
        }
        String isbn = BookService.normalizeIsbn(parts[0]);
        Book book = readBody(request, Book.class);
        book.setIsbn(isbn);
        run(() -> {
            books.updateBook(book);
            writeJson(response, book);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: DELETE " + request.getRequestURI());
        }
        String isbn = BookService.normalizeIsbn(parts[0]);
        run(() -> {
            books.deleteBook(isbn);
            noContent(response);
        });
    }
}
