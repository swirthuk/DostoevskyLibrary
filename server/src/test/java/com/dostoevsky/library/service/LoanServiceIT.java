package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.BookCopyDao;
import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.dao.LibraryStaffDao;
import com.dostoevsky.library.dao.LoanDao;
import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционные тесты выдачи и возврата: работают с реальной БД
 * (нужен запущенный MySQL с выполненными schema.sql и seed.sql).
 *
 * Тест использует свободный экземпляр, а после прогона удаляет созданные
 * им записи и возвращает статус экземпляра в «Доступен».
 */
class LoanServiceIT {

    private static final String TEST_INVENTORY = "INV-0012";

    private final LoanService loanService = new LoanService();
    private final LoanDao loanDao = new LoanDao();
    private final BookCopyDao copyDao = new BookCopyDao();
    private final ReaderDao readerDao = new ReaderDao();
    private final HallDao hallDao = new HallDao();
    private final LibraryStaffDao staffDao = new LibraryStaffDao();

    private final List<Integer> createdLoans = new ArrayList<>();
    private int copyId;
    private int readerId;
    private int staffId;
    private int hallId;

    @BeforeEach
    void setUp() throws SQLException {
        AuthenticatedUser admin = new AuthService().login("admin", "admin123");
        assertNotNull(admin, "seed.sql должен содержать admin/admin123");
        Session.start(admin);

        BookCopy copy = copyDao.findByInventoryNumber(TEST_INVENTORY);
        assertNotNull(copy, "Ожидался экземпляр " + TEST_INVENTORY + " из seed.sql");
        copyId = copy.getCopyId();
        Reader reader = readerDao.findByLogin("ivanov");
        assertNotNull(reader, "Ожидался читатель ivanov из seed.sql");
        readerId = reader.getReaderId();
        staffId = staffDao.findByLogin("admin").getStaffId();
        hallId = hallDao.findAll().get(0).getHallId();
        copyDao.updateStatus(copyId, BookCopy.AVAILABLE);
    }

    @AfterEach
    void tearDown() throws SQLException {
        try (Connection con = DBUtil.getConnection()) {
            for (Integer id : createdLoans) {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM loans WHERE loan_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
            }
        }
        copyDao.updateStatus(copyId, BookCopy.AVAILABLE);
        Session.logout();
    }

    @Test
    @DisplayName("Выдача меняет статус экземпляра и создаёт активную выдачу")
    void issueLoanMarksCopyAsIssued() throws SQLException {
        Loan loan = loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(14));
        createdLoans.add(loan.getLoanId());

        assertEquals(BookCopy.ISSUED, copyDao.findById(copyId).getStatus());
        Loan saved = loanDao.findById(loan.getLoanId());
        assertNull(saved.getActualReturnDate(), "новая выдача ещё не возвращена");
        assertEquals(LocalDate.now(), saved.getIssueDate().toLocalDate());
        assertTrue(saved.isActive());
    }

    @Test
    @DisplayName("Повторная выдача того же экземпляра запрещена")
    void secondIssueIsRejected() throws SQLException {
        Loan first = loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(7));
        createdLoans.add(first.getLoanId());

        LibraryException error = assertThrows(LibraryException.class,
                () -> loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(7)));
        assertTrue(error.getMessage().contains("нельзя") || error.getMessage().contains("уже выдан"),
                "ожидалось понятное сообщение, получено: " + error.getMessage());
    }

    @Test
    @DisplayName("Возврат закрывает выдачу и освобождает экземпляр")
    void returnLoanReleasesCopy() throws SQLException {
        Loan loan = loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(10));
        createdLoans.add(loan.getLoanId());

        loanService.returnLoan(loan.getLoanId(), LocalDate.now(), hallId, staffId, false);

        Loan closed = loanDao.findById(loan.getLoanId());
        assertNotNull(closed.getActualReturnDate());
        assertEquals(hallId, closed.getReturnHallId());
        assertEquals(BookCopy.AVAILABLE, copyDao.findById(copyId).getStatus());
    }

    @Test
    @DisplayName("Возврат повреждённого экземпляра переводит его в статус «Повреждён»")
    void returnDamagedCopyMarksItDamaged() throws SQLException {
        Loan loan = loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(5));
        createdLoans.add(loan.getLoanId());

        loanService.returnLoan(loan.getLoanId(), LocalDate.now(), hallId, staffId, true);

        assertEquals(BookCopy.DAMAGED, copyDao.findById(copyId).getStatus());
    }

    @Test
    @DisplayName("Повторный возврат уже закрытой выдачи отклоняется")
    void secondReturnIsRejected() throws SQLException {
        Loan loan = loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().plusDays(3));
        createdLoans.add(loan.getLoanId());
        loanService.returnLoan(loan.getLoanId(), LocalDate.now(), hallId, staffId, false);

        assertThrows(LibraryException.class,
                () -> loanService.returnLoan(loan.getLoanId(), LocalDate.now(), hallId, staffId, false));
    }

    @Test
    @DisplayName("Последние операции и история экземпляра доступны")
    void recentAndCopyHistory() throws SQLException {
        List<Loan> recent = loanService.getRecent(5);
        assertTrue(recent.size() <= 5);
        assertTrue(recent.stream().allMatch(l -> l.getBookTitle() != null && l.getReaderName() != null));

        List<Loan> copyHistory = loanService.getHistoryByCopy(1);
        assertTrue(copyHistory.stream().anyMatch(l -> l.getCopyId() == 1));
        assertTrue(copyHistory.stream().allMatch(l -> l.getCopyId() == 1));
    }

    @Test
    @DisplayName("Просроченные выдачи определяются по планируемой дате")
    void overdueLoansAreDetected() throws SQLException {
        // Тест не зависит от текущего состояния seed: сам создаёт просроченную выдачу.
        int loanId;
        try (Connection con = DBUtil.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO loans (reader_id, copy_id, staff_id, issue_date, planned_return_date,"
                             + " actual_return_date, issue_hall_id, return_hall_id)"
                             + " VALUES (?, ?, ?, DATE_SUB(CURDATE(), INTERVAL 20 DAY),"
                             + " DATE_SUB(CURDATE(), INTERVAL 5 DAY), NULL, ?, NULL)",
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, readerId);
            ps.setInt(2, copyId);
            ps.setInt(3, staffId);
            ps.setInt(4, hallId);
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                keys.next();
                loanId = keys.getInt(1);
            }
        }

        try {
            List<Loan> overdue = loanService.getOverdueLoans();
            assertTrue(overdue.stream().anyMatch(l -> l.getLoanId() == loanId),
                    "созданная просроченная выдача должна попасть в список");
            assertTrue(overdue.stream().allMatch(Loan::isOverdue));
        } finally {
            try (Connection con = DBUtil.getConnection();
                 PreparedStatement ps = con.prepareStatement("DELETE FROM loans WHERE loan_id = ?")) {
                ps.setInt(1, loanId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    @DisplayName("Дата возврата в прошлом не принимается")
    void pastReturnDateIsRejected() {
        assertThrows(LibraryException.class,
                () -> loanService.issueLoan(readerId, copyId, staffId, hallId, LocalDate.now().minusDays(1)));
    }
}
