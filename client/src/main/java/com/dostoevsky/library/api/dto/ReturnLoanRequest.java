package com.dostoevsky.library.api.dto;

/** Запрос на возврат книги. */
public record ReturnLoanRequest(String returnDate, int returnHallId, boolean damaged) {
}
