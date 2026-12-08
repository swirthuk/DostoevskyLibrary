package com.dostoevsky.library.api.dto;

/** Восемь показателей экрана «Обзор» — одним ответом сервера. */
public record DashboardStats(int totalBooks,
                             int totalCopies,
                             int availableCopies,
                             int issuedCopies,
                             int activeLoans,
                             int overdueLoans,
                             int totalReaders,
                             int totalHalls) {
}
