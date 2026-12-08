package com.dostoevsky.library.api;

/**
 * Ошибка обращения к серверу: текст от сервера и HTTP-код.
 *
 * <p>Код 0 означает, что до сервера не удалось достучаться вовсе
 * (он не запущен или недоступен по сети).</p>
 */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }

    /** Сервер недоступен (нет соединения). */
    public boolean isServerUnavailable() {
        return status == 0;
    }
}
