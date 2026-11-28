package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.LibraryStaffDao;
import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.LibraryStaff;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.util.BCryptUtil;
import java.sql.SQLException;

/**
 * Аутентификация. Один экран входа обслуживает обе роли:
 * сначала проверяется сотрудник, затем читатель.
 */
public class AuthService {

    private final LibraryStaffDao staffDao = new LibraryStaffDao();
    private final ReaderDao readerDao = new ReaderDao();

    /**
     * Проверяет логин и пароль.
     *
     * @return вошедший пользователь либо {@code null}, если учётные данные неверны
     */
    public AuthenticatedUser login(String login, String plainPassword) throws SQLException {
        if (login == null || login.isBlank() || plainPassword == null || plainPassword.isEmpty()) {
            return null;
        }
        String normalizedLogin = login.trim();

        LibraryStaff staff = staffDao.findByLogin(normalizedLogin);
        if (staff != null && matches(plainPassword, staff.getPasswordHash())) {
            return AuthenticatedUser.librarian(staff.getStaffId(), staff.getLogin(), staff.getFullName());
        }

        Reader reader = readerDao.findByLogin(normalizedLogin);
        if (reader != null && matches(plainPassword, reader.getPasswordHash())) {
            return AuthenticatedUser.reader(reader.getReaderId(), reader.getLogin(), reader.getFullName());
        }
        return null;
    }

    public LibraryStaff authenticateStaff(String login, String plainPassword) throws SQLException {
        LibraryStaff staff = staffDao.findByLogin(login);
        return staff != null && matches(plainPassword, staff.getPasswordHash()) ? staff : null;
    }

    public Reader authenticateReader(String login, String plainPassword) throws SQLException {
        if (login == null) {
            return null;
        }
        Reader reader = readerDao.findByLogin(login);
        return reader != null && matches(plainPassword, reader.getPasswordHash()) ? reader : null;
    }

    /** Логин свободен и среди сотрудников, и среди читателей. */
    public boolean isLoginAvailable(String login) throws SQLException {
        return !staffDao.isLoginTaken(login) && !readerDao.isLoginTaken(login);
    }

    private boolean matches(String plainPassword, String hash) {
        if (hash == null || hash.isBlank()) {
            return false;
        }
        try {
            return BCryptUtil.checkPassword(plainPassword, hash);
        } catch (IllegalArgumentException e) {
            // повреждённый хеш в БД не должен пускать пользователя внутрь
            return false;
        }
    }
}
