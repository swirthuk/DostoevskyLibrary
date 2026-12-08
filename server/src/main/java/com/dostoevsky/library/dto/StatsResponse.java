package com.dostoevsky.library.dto;

/** Показатели для экрана «Обзор»: один запрос вместо восьми. */
public record StatsResponse(int totalBooks,
                            int totalCopies,
                            int availableCopies,
                            int issuedCopies,
                            int activeLoans,
                            int overdueLoans,
                            int totalReaders,
                            int totalHalls) {
}
