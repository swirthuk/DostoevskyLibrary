package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.dao.BookDao;
import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.dao.LoanDao;
import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Loan;
import java.sql.SQLException;
import java.util.List;

/** Сводные показатели для главной панели библиотекаря. */
public class StatisticsService {

    private final BookDao bookDao = new BookDao();
    private final BookCopyDao copyDao = new BookCopyDao();
    private final ReaderDao readerDao = new ReaderDao();
    private final HallDao hallDao = new HallDao();
    private final LoanDao loanDao = new LoanDao();

    public int getTotalBooks() throws SQLException {
        return bookDao.findAll().size();
    }

    public int getTotalCopies() throws SQLException {
        return copyDao.findAll().size();
    }

    /** Экземпляры, которые можно выдать прямо сейчас. */
    public int getAvailableCopies() throws SQLException {
        return (int) copyDao.findAll().stream()
                .filter(c -> BookCopy.AVAILABLE.equals(c.getStatus()))
                .count();
    }

    /** Экземпляры, находящиеся у читателей. */
    public int getIssuedCopies() throws SQLException {
        return (int) copyDao.findAll().stream()
                .filter(c -> BookCopy.ISSUED.equals(c.getStatus()))
                .count();
    }

    public int getTotalReaders() throws SQLException {
        return readerDao.findAll().size();
    }

    public int getTotalHalls() throws SQLException {
        return hallDao.findAll().size();
    }

    /** Незакрытые выдачи. */
    public int getActiveLoansCount() throws SQLException {
        List<Loan> all = loanDao.findAll();
        return (int) all.stream().filter(Loan::isActive).count();
    }

    /** Просроченные выдачи. */
    public int getOverdueLoansCount() throws SQLException {
        return loanDao.findOverdue().size();
    }
}
