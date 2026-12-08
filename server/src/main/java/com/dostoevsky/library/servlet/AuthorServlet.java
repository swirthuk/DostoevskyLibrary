package com.dostoevsky.library.servlet;

import com.dostoevsky.library.service.BookService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Авторы книг — нужны для выпадающего списка в форме книги. */
public class AuthorServlet extends BaseServlet {

    private final BookService books = new BookService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        run(() -> writeJson(response, books.getAllAuthors()));
    }
}
