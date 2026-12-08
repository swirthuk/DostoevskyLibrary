package com.dostoevsky.library.dto;

/** Запрос на возврат книги: дата, зал и состояние экземпляра. */
public record ReturnLoanRequest(String returnDate, int returnHallId, boolean damaged) {
}
