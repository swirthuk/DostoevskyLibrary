package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.dao.LibraryStaffDao;
import com.dostoevsky.library.dao.LoanDao;
import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.util.DBUtil;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Выдача и возврат книг.
 *
 * <p>Обе операции меняют две таблицы (loans и book_copies), поэтому выполняются
 * в одной транзакции с блокировкой строки экземпляра — двойная выдача
 * одного экземпляра невозможна.</p>
 */
public class LoanService {

    private final LoanDao loanDao = new LoanDao();
    private final BookCopyDao copyDao = new BookCopyDao();
    private final ReaderDao readerDao = new ReaderDao();
    private final LibraryStaffDao staffDao = new LibraryStaffDao();
    private final HallDao hallDao = new HallDao();

    /**
     * Выдаёт экземпляр читателю: проверки → запись в loans → статус «Выдан».
     */
    public Loan issueLoan(int readerId, int copyId, int staffId, int hallId,
                          LocalDate plannedReturnDate) throws SQLException {
        Session.requireLibrarian();
        if (plannedReturnDate == null) {
            throw new LibraryException("Укажите планируемую дату возврата");
        }
        if (plannedReturnDate.isBefore(LocalDate.now())) {
            throw new LibraryException("Планируемая дата возврата не может быть в прошлом");
        }
        com.dostoevsky.library.model.Reader reader = readerDao.findById(readerId);
        if (reader == null) {
            throw new LibraryException("Читатель не найден");
        }
        if (staffDao.findById(staffId) == null) {
            throw new LibraryException("Сотрудник не найден");
        }
        if (hallDao.findById(hallId) == null) {
            throw new LibraryException("Зал выдачи не найден");
        }

        Loan saved = DBUtil.inTransaction(connection -> {
            BookCopy copy = copyDao.findByIdForUpdate(connection, copyId);
            if (copy == null) {
                throw new LibraryException("Экземпляр не найден");
            }
            if (!BookCopy.AVAILABLE.equals(copy.getStatus())) {
                throw new LibraryException("Экземпляр " + copy.getInventoryNumber()
                        + " выдать нельзя: статус «" + copy.getStatus() + "»");
            }
            if (loanDao.hasActiveLoan(connection, copyId)) {
                throw new LibraryException("Экземпляр " + copy.getInventoryNumber()
                        + " уже выдан и ещё не возвращён");
            }

            Loan loan = new Loan();
            loan.setReaderId(readerId);
            loan.setCopyId(copyId);
            loan.setStaffId(staffId);
            loan.setIssueDate(Date.valueOf(LocalDate.now()));
            loan.setPlannedReturnDate(Date.valueOf(plannedReturnDate));
            loan.setIssueHallId(hallId);

            loanDao.insert(connection, loan);
            copyDao.updateStatus(connection, copyId, BookCopy.ISSUED);
            return loan;
        });

        NotificationCenter.push(NotificationCenter.Kind.SUCCESS, "Выдача",
                "«" + saved.getBookTitle() + "» — " + reader.getFullName());
        return saved;
    }

    /**
     * Оформляет возврат. Если книга возвращена повреждённой, экземпляр
     * переводится в статус «Повреждён», иначе — «Доступен». История сохраняется.
     */
    public void returnLoan(int loanId, LocalDate returnDate, int returnHallId,
                           int staffId, boolean damaged) throws SQLException {
        Session.requireLibrarian();
        if (returnDate == null) {
            throw new LibraryException("Укажите дату возврата");
        }
        if (hallDao.findById(returnHallId) == null) {
            throw new LibraryException("Зал возврата не найден");
        }

        Loan[] returned = new Loan[1];
        DBUtil.inTransaction(connection -> {
            Loan loan = loanDao.findByIdForUpdate(connection, loanId);
            if (loan == null) {
                throw new LibraryException("Выдача не найдена");
            }
            if (!loan.isActive()) {
                throw new LibraryException("Эта выдача уже закрыта " + loan.getActualReturnDate());
            }
            if (returnDate.isBefore(loan.getIssueDate().toLocalDate())) {
                throw new LibraryException("Дата возврата раньше даты выдачи");
            }

            loanDao.markReturned(connection, loanId, Date.valueOf(returnDate), returnHallId, staffId);
            copyDao.updateStatus(connection, loan.getCopyId(),
                    damaged ? BookCopy.DAMAGED : BookCopy.AVAILABLE);
            returned[0] = loan;
            return null;
        });

        Loan loan = returned[0];
        NotificationCenter.push(NotificationCenter.Kind.INFO,
                damaged ? "Возврат с повреждением" : "Возврат",
                "«" + loan.getBookTitle() + "» — " + loan.getReaderName());
    }

    /** Все выдачи (история операций). */
    public List<Loan> getHistory() throws SQLException {
        return loanDao.findAll();
    }

    /** История выдач конкретного читателя. */
    public List<Loan> getHistoryByReader(int readerId) throws SQLException {
        return loanDao.findByReader(readerId);
    }

    /** Текущие (незакрытые) выдачи. */
    public List<Loan> getActiveLoans() throws SQLException {
        return loanDao.findAll().stream().filter(Loan::isActive).toList();
    }

    /** Просроченные выдачи: не возвращены, срок истёк. */
    public List<Loan> getOverdueLoans() throws SQLException {
        return loanDao.findOverdue();
    }

    /** История выдач конкретного экземпляра. */
    public List<Loan> getHistoryByCopy(int copyId) throws SQLException {
        return loanDao.findByCopy(copyId);
    }

    /** Последние операции библиотеки (для обзора). */
    public List<Loan> getRecent(int limit) throws SQLException {
        return loanDao.findRecent(limit);
    }
}
