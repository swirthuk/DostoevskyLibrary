package com.dostoevsky.library.api;

import com.dostoevsky.library.api.dto.AvailabilityResponse;
import com.dostoevsky.library.api.dto.DashboardStats;
import com.dostoevsky.library.api.dto.ErrorResponse;
import com.dostoevsky.library.api.dto.LoginRequest;
import com.dostoevsky.library.api.dto.LoginResponse;
import com.dostoevsky.library.api.dto.NameRequest;
import com.dostoevsky.library.api.dto.ReaderUpdateRequest;
import com.dostoevsky.library.api.dto.RegisterRequest;
import com.dostoevsky.library.api.dto.StatusRequest;
import com.dostoevsky.library.model.Author;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.util.Json;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Единственная точка обращения к серверу.
 *
 * <p>Каждый метод — один HTTP-запрос. Ответ приходит в JSON и сразу
 * превращается в объекты модели, поэтому контроллеры работают с теми же
 * типами, что и раньше, и не знают ни про HTTP, ни про JSON.</p>
 *
 * <p>Если сервер ответил ошибкой, бросается {@link ApiException} с текстом
 * от сервера (например, «Инвентарный номер уже занят»). Контроллер показывает
 * этот текст пользователю.</p>
 */
public final class ApiClient {

    private static final ApiClient INSTANCE = new ApiClient();

    private static final int MAX_COVER_BYTES = 5 * 1024 * 1024;

    private final String baseUrl;
    private final HttpClient http;

    private String token;

    private ApiClient() {
        this(ApiConfig.baseUrl());
    }

    /** Конструктор для тестов: можно направить клиент на другой адрес. */
    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    public static ApiClient get() {
        return INSTANCE;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String token() {
        return token;
    }

    // ---------------------------------------------------------------- вход

    /** Вход: при успехе запоминает токен и возвращает пользователя. */
    public AuthenticatedUser login(String login, String password) {
        LoginResponse response = read("POST", "/auth/login",
                new LoginRequest(login, password), LoginResponse.class);
        this.token = response.token();
        return response.user();
    }

    /** Выход: сервер перестаёт принимать токен. */
    public void logout() {
        try {
            if (token != null) {
                request("POST", "/auth/logout", null);
            }
        } catch (ApiException ignored) {
            // даже если сервер недоступен, клиент должен выйти из аккаунта
        } finally {
            token = null;
        }
    }

    /** Кто вошёл по сохранённому токену. */
    public AuthenticatedUser me() {
        return read("GET", "/auth/me", null, AuthenticatedUser.class);
    }

    // --------------------------------------------------------------- книги

    public List<Book> getAllBooks() {
        return readList("GET", "/books", Book.class);
    }

    /** Поиск по названию, автору, ISBN или жанру (фильтрация на стороне клиента). */
    public List<Book> searchBooks(String query) {
        List<Book> all = getAllBooks();
        if (query == null || query.isBlank()) {
            return all;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(book -> contains(book.getTitle(), q)
                        || contains(book.getAuthorName(), q)
                        || contains(book.getIsbn(), q)
                        || contains(book.getGenre(), q))
                .toList();
    }

    public Book getBook(String isbn) {
        return read("GET", "/books/" + isbn, null, Book.class);
    }

    public void addBook(Book book) {
        request("POST", "/books", book);
    }

    public void updateBook(Book book) {
        request("PUT", "/books/" + book.getIsbn(), book);
    }

    public void deleteBook(String isbn) {
        request("DELETE", "/books/" + isbn, null);
    }

    public List<Author> getAllAuthors() {
        return readList("GET", "/authors", Author.class);
    }

    // ----------------------------------------------------------- экземпляры

    public List<BookCopy> getAllCopies() {
        return readList("GET", "/copies", BookCopy.class);
    }

    public List<BookCopy> getCopiesOf(String isbn) {
        return readList("GET", "/copies?isbn=" + encode(isbn), BookCopy.class);
    }

    public BookCopy addCopy(BookCopy copy) {
        return read("POST", "/copies", copy, BookCopy.class);
    }

    public void changeCopyStatus(int copyId, String status) {
        request("PUT", "/copies/" + copyId + "/status", new StatusRequest(status));
    }

    public void deleteCopy(int copyId) {
        request("DELETE", "/copies/" + copyId, null);
    }

    // ------------------------------------------------------------- читатели

    public List<Reader> getAllReaders() {
        return readList("GET", "/readers", Reader.class);
    }

    /** Поиск читателя по ФИО, логину, телефону или почте (на стороне клиента). */
    public List<Reader> searchReaders(String query) {
        List<Reader> all = getAllReaders();
        if (query == null || query.isBlank()) {
            return all;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(reader -> contains(reader.getFullName(), q)
                        || contains(reader.getLogin(), q)
                        || contains(reader.getPhone(), q)
                        || contains(reader.getEmail(), q))
                .toList();
    }

    /** Создание читателя библиотекарем. */
    public Reader registerReader(Reader reader, String password) {
        return read("POST", "/readers", new RegisterRequest(reader, password), Reader.class);
    }

    /** Самостоятельная регистрация с экрана входа. */
    public Reader registerReaderPublic(Reader reader, String password) {
        return read("POST", "/readers/register", new RegisterRequest(reader, password), Reader.class);
    }

    public Reader updateReader(Reader reader, String newPassword) {
        return read("PUT", "/readers/" + reader.getReaderId(),
                new ReaderUpdateRequest(reader, newPassword), Reader.class);
    }

    public boolean isLoginAvailable(String login) {
        return read("GET", "/readers/login-available?login=" + encode(login),
                null, AvailabilityResponse.class).available();
    }

    // ----------------------------------------------------------------- залы

    public List<Hall> getAllHalls() {
        return readList("GET", "/halls", Hall.class);
    }

    public void addHall(String name) {
        request("POST", "/halls", new NameRequest(name));
    }

    public void renameHall(int hallId, String name) {
        request("PUT", "/halls/" + hallId, new NameRequest(name));
    }

    public void deleteHall(int hallId) {
        request("DELETE", "/halls/" + hallId, null);
    }

    // ------------------------------------------------------- выдачи и возврат

    public List<Loan> getHistory() {
        return readList("GET", "/loans?scope=all", Loan.class);
    }

    public List<Loan> getActiveLoans() {
        return readList("GET", "/loans?scope=active", Loan.class);
    }

    public List<Loan> getOverdueLoans() {
        return readList("GET", "/loans?scope=overdue", Loan.class);
    }

    public List<Loan> getRecent(int limit) {
        return readList("GET", "/loans?scope=recent&limit=" + limit, Loan.class);
    }

    /** Выдачи вошедшего читателя. */
    public List<Loan> getMyLoans() {
        return readList("GET", "/loans/my", Loan.class);
    }

    /** История выдач конкретного читателя (для библиотекаря). */
    public List<Loan> getHistoryByReader(int readerId) {
        return readList("GET", "/loans?readerId=" + readerId, Loan.class);
    }

    /** История выдач конкретного экземпляра (для библиотекаря). */
    public List<Loan> getHistoryByCopy(int copyId) {
        return readList("GET", "/loans?copyId=" + copyId, Loan.class);
    }

    /** Выдача книги: сотрудника сервер берёт из токена. */
    public Loan issueLoan(int readerId, int copyId, int hallId, LocalDate plannedReturnDate) {
        return read("POST", "/loans", new com.dostoevsky.library.api.dto.IssueLoanRequest(
                readerId, copyId, hallId, plannedReturnDate.toString()), Loan.class);
    }

    public void returnLoan(int loanId, LocalDate returnDate, int returnHallId, boolean damaged) {
        request("POST", "/loans/" + loanId + "/return",
                new com.dostoevsky.library.api.dto.ReturnLoanRequest(
                        returnDate.toString(), returnHallId, damaged));
    }

    // ---------------------------------------------------------- статистика

    public DashboardStats stats() {
        return read("GET", "/stats", null, DashboardStats.class);
    }

    // -------------------------------------------------------------- обложки

    /** Байты обложки или null, если обложки нет. */
    public byte[] cover(String isbn) {
        try {
            return requestBytes("GET", "/covers/" + isbn);
        } catch (ApiException e) {
            if (e.status() == 404) {
                return null;
            }
            throw e;
        }
    }

    public void uploadCover(String isbn, File file) {
        if (file == null || !file.isFile()) {
            throw new ApiException(400, "Файл обложки не найден");
        }
        if (file.length() > MAX_COVER_BYTES) {
            throw new ApiException(400, "Файл больше 5 МБ — выберите изображение поменьше");
        }
        try {
            byte[] data = Files.readAllBytes(file.toPath());
            HttpRequest.Builder builder = builder("POST", "/covers/" + isbn)
                    .header("Content-Type", "application/octet-stream")
                    .header("X-File-Name", URLEncoder.encode(file.getName(), StandardCharsets.UTF_8))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(data));
            send(builder.build());
        } catch (IOException e) {
            throw new ApiException(0, "Не удалось прочитать выбранный файл: " + e.getMessage());
        }
    }

    public void removeCover(String isbn) {
        request("DELETE", "/covers/" + isbn, null);
    }

    // ------------------------------------------------------- HTTP-механика

    private HttpRequest.Builder builder(String method, String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private String request(String method, String path, Object body) {
        HttpRequest.Builder builder = builder(method, path);
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json; charset=utf-8")
                    .method(method, HttpRequest.BodyPublishers.ofString(
                            Json.write(body), StandardCharsets.UTF_8));
        }
        return send(builder.build());
    }

    private byte[] requestBytes(String method, String path) {
        HttpRequest request = builder(method, path)
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }
            throw new ApiException(response.statusCode(),
                    errorMessage(response.statusCode(),
                            new String(response.body(), StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw unavailable(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Запрос прерван");
        }
    }

    private String send(HttpRequest request) {
        try {
            HttpResponse<String> response = http.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return response.body();
            }
            throw new ApiException(status, errorMessage(status, response.body()));
        } catch (IOException e) {
            throw unavailable(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Запрос прерван");
        }
    }

    private ApiException unavailable(IOException e) {
        return new ApiException(0,
                "Сервер недоступен. Запустите его командой start-server.cmd и повторите попытку.");
    }

    private <T> T read(String method, String path, Object body, Class<T> type) {
        return Json.read(request(method, path, body), type);
    }

    private <T> List<T> readList(String method, String path, Class<T> type) {
        return Json.readList(request(method, path, null), type);
    }

    private String errorMessage(int status, String body) {
        try {
            ErrorResponse response = Json.read(body, ErrorResponse.class);
            if (response != null && response.error() != null && !response.error().isBlank()) {
                return response.error();
            }
        } catch (RuntimeException ignored) {
            // тело не JSON — покажем сообщение по коду
        }
        return switch (status) {
            case 400 -> "Некорректный запрос";
            case 401 -> "Требуется вход в систему";
            case 403 -> "Недостаточно прав";
            case 404 -> "Не найдено";
            default -> "Ошибка сервера (" + status + ")";
        };
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
