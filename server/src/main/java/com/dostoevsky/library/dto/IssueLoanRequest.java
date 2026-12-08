package com.dostoevsky.library.dto;

/**
 * Запрос на выдачу книги. Сотрудник, оформивший выдачу, здесь не передаётся:
 * сервер берёт его из токена, чтобы клиент не мог выдать книгу от чужого имени.
 */
public record IssueLoanRequest(int readerId, int copyId, int hallId, String plannedReturnDate) {
}
