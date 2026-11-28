package com.dostoevsky.library.service;

/**
 * Ошибка бизнес-логики с сообщением для пользователя.
 *
 * <p>Наследуется от RuntimeException, чтобы её можно было выбрасывать
 * из транзакционных лямбд без объявления в сигнатуре; UI ловит её отдельно
 * от SQLException и показывает человеческий текст.</p>
 */
public class LibraryException extends RuntimeException {

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
