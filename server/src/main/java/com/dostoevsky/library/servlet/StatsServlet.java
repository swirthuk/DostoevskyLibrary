package com.dostoevsky.library.servlet;

import com.dostoevsky.library.dto.StatsResponse;
import com.dostoevsky.library.service.Session;
import com.dostoevsky.library.service.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Показатели для экрана «Обзор».
 * Все восемь чисел считаются одним запросом {@code GET /api/stats}.
 */
public class StatsServlet extends BaseServlet {

    private final StatisticsService stats = new StatisticsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Session.requireLibrarian();
        run(() -> writeJson(response, new StatsResponse(
                stats.getTotalBooks(),
                stats.getTotalCopies(),
                stats.getAvailableCopies(),
                stats.getIssuedCopies(),
                stats.getActiveLoansCount(),
                stats.getOverdueLoansCount(),
                stats.getTotalReaders(),
                stats.getTotalHalls())));
    }
}
