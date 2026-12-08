package com.dostoevsky.library.servlet;

import com.dostoevsky.library.dto.IssueLoanRequest;
import com.dostoevsky.library.dto.ReturnLoanRequest;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.LoanService;
import com.dostoevsky.library.service.NotFoundException;
import com.dostoevsky.library.service.Session;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Выдача и возврат книг.
 *
 * <pre>
 * GET  /api/loans?scope=all|active|overdue|recent&limit=5  — история (библиотекарь)
 * GET  /api/loans/my                                       — книги читателя
 * POST /api/loans                                          — выдать (библиотекарь)
 * POST /api/loans/{id}/return                              — вернуть (библиотекарь)
 * </pre>
 *
 * <p>Сотрудник, оформивший операцию, берётся из токена, а не из тела запроса.</p>
 */
public class LoanServlet extends BaseServlet {

    private final LoanService loans = new LoanService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);

        if (parts.length == 1 && "my".equals(parts[0])) {
            int readerId = Session.requireReaderId();
            run(() -> writeJson(response, loans.getHistoryByReader(readerId)));
            return;
        }

        if (parts.length != 0) {
            throw new NotFoundException("Неизвестный запрос: GET " + request.getRequestURI());
        }

        Session.requireLibrarian();

        String readerIdParam = request.getParameter("readerId");
        if (readerIdParam != null && !readerIdParam.isBlank()) {
            int readerId = number(readerIdParam, "идентификатор читателя");
            run(() -> writeJson(response, loans.getHistoryByReader(readerId)));
            return;
        }

        String copyIdParam = request.getParameter("copyId");
        if (copyIdParam != null && !copyIdParam.isBlank()) {
            int copyId = number(copyIdParam, "идентификатор экземпляра");
            run(() -> writeJson(response, loans.getHistoryByCopy(copyId)));
            return;
        }

        String scope = request.getParameter("scope");

        if (scope == null || scope.isBlank() || "all".equals(scope)) {
            run(() -> writeJson(response, loans.getHistory()));
        } else if ("active".equals(scope)) {
            run(() -> writeJson(response, loans.getActiveLoans()));
        } else if ("overdue".equals(scope)) {
            run(() -> writeJson(response, loans.getOverdueLoans()));
        } else if ("recent".equals(scope)) {
            int limit = limitOf(request);
            run(() -> writeJson(response, loans.getRecent(limit)));
        } else {
            throw new LibraryException("Неизвестный параметр scope: " + scope);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String[] parts = parts(request);

        if (parts.length == 0) {
            IssueLoanRequest body = readBody(request, IssueLoanRequest.class);
            run(() -> {
                Loan loan = loans.issueLoan(
                        body.readerId(),
                        body.copyId(),
                        Session.current().id(),
                        body.hallId(),
                        date(body.plannedReturnDate(), "планируемая дата возврата"));
                writeJson(response, HttpServletResponse.SC_CREATED, loan);
            });
            return;
        }

        if (parts.length == 2 && "return".equals(parts[1])) {
            int loanId = number(parts[0], "идентификатор выдачи");
            ReturnLoanRequest body = readBody(request, ReturnLoanRequest.class);
            run(() -> {
                loans.returnLoan(
                        loanId,
                        date(body.returnDate(), "дата возврата"),
                        body.returnHallId(),
                        Session.current().id(),
                        body.damaged());
                noContent(response);
            });
            return;
        }

        throw new NotFoundException("Неизвестный запрос: POST " + request.getRequestURI());
    }

    private int limitOf(HttpServletRequest request) {
        String limit = request.getParameter("limit");
        if (limit == null || limit.isBlank()) {
            return 5;
        }
        int value = number(limit, "лимит записей");
        return value <= 0 ? 5 : Math.min(value, 100);
    }
}
