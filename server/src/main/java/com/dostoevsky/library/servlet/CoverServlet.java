package com.dostoevsky.library.servlet;

import com.dostoevsky.library.service.CoverService;
import com.dostoevsky.library.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Обложки книг. Файлы лежат на сервере в каталоге {@code covers/};
 * клиент получает готовую картинку и не знает, где она хранится.
 *
 * <pre>
 * GET    /api/covers/{isbn}  — байты изображения
 * POST   /api/covers/{isbn}  — загрузка (библиотекарь), тело — сам файл,
 *                              заголовок X-File-Name — имя файла с расширением
 * DELETE /api/covers/{isbn}  — удалить (библиотекарь)
 * </pre>
 */
public class CoverServlet extends BaseServlet {

    private static final String FILE_NAME_HEADER = "X-File-Name";

    private final CoverService covers = new CoverService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String isbn = isbnOf(request);
        run(() -> {
            if (!covers.hasCover(isbn)) {
                throw new NotFoundException("У книги " + isbn + " нет обложки");
            }
            byte[] data = covers.load(isbn);
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType(covers.contentType(isbn));
            response.setContentLength(data.length);
            response.getOutputStream().write(data);
        });
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String isbn = isbnOf(request);
        String encodedName = request.getHeader(FILE_NAME_HEADER);
        String fileName = encodedName == null
                ? ""
                : URLDecoder.decode(encodedName, StandardCharsets.UTF_8);
        byte[] data = request.getInputStream().readAllBytes();
        run(() -> {
            covers.save(isbn, fileName, data);
            noContent(response);
        });
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String isbn = isbnOf(request);
        run(() -> {
            covers.remove(isbn);
            noContent(response);
        });
    }

    private String isbnOf(HttpServletRequest request) {
        String[] parts = parts(request);
        if (parts.length != 1) {
            throw new NotFoundException("Неизвестный запрос: " + request.getRequestURI());
        }
        return parts[0];
    }
}
