package com.dostoevsky.library.api.dto;

/** Запрос на выдачу книги (сотрудник определяется по токену). */
public record IssueLoanRequest(int readerId, int copyId, int hallId, String plannedReturnDate) {
}
