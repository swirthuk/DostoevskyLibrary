package com.dostoevsky.library.service;

/**
 * Ошибка бизнес-правила: неправильный ввод, занятый инвентарный номер,
 * попытка удалить книгу с экземплярами и т. п.
 *
 * <p>Содержит HTTP-код, с которым сервер ответит клиенту. По умолчанию — 400
 * (некорректный запрос); наследники уточняют код: 401, 403, 404.</p>
 */
public class LibraryException extends RuntimeException {

    private final int status;

    public LibraryException(String message) {
        this(message, 400, null);
    }

    public LibraryException(String message, Throwable cause) {
        this(message, 400, cause);
    }

    protected LibraryException(String message, int status) {
        this(message, status, null);
    }

    protected LibraryException(String message, int status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    /** HTTP-код ответа клиенту. */
    public int status() {
        return status;
    }
}
