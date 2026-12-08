package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.LibraryStaffDao;
import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.util.BCryptUtil;
import java.sql.SQLException;
import java.util.List;

/** Регистрация и поиск читателей. */
public class ReaderService {

    private final ReaderDao readerDao = new ReaderDao();
    private final LibraryStaffDao staffDao = new LibraryStaffDao();

    public List<Reader> getAllReaders() throws SQLException {
        return readerDao.findAll();
    }

    public Reader getReaderById(int id) throws SQLException {
        return readerDao.findById(id);
    }

    public Reader findByLogin(String login) throws SQLException {
        return readerDao.findByLogin(login);
    }

    /** Поиск читателя по ФИО, логину, телефону или почте. */
    public List<Reader> search(String query) throws SQLException {
        List<Reader> all = readerDao.findAll();
        if (query == null || query.isBlank()) {
            return all;
        }
        String q = query.trim().toLowerCase();
        return all.stream()
                .filter(r -> matches(r.getFullName(), q)
                        || matches(r.getLogin(), q)
                        || matches(r.getPhone(), q)
                        || matches(r.getEmail(), q))
                .toList();
    }

    private boolean matches(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    /**
     * Регистрирует читателя. Если задан пароль — создаётся учётная запись
     * (логин обязателен и уникален среди читателей и сотрудников).
     * Без пароля читатель заводится без аккаунта (оба поля NULL).
     */
    public void registerReader(Reader reader, String plainPassword) throws SQLException {
        String login = reader.getLogin();
        boolean hasLogin = login != null && !login.isBlank();

        if (plainPassword != null && !plainPassword.isBlank()) {
            if (!hasLogin) {
                throw new LibraryException("Для учётной записи нужен логин");
            }
            if (plainPassword.length() < 6) {
                throw new LibraryException("Пароль должен быть не короче 6 символов");
            }
            if (readerDao.isLoginTaken(login) || staffDao.isLoginTaken(login)) {
                throw new LibraryException("Логин «" + login + "» уже занят");
            }
            reader.setLogin(login);
            reader.setPasswordHash(BCryptUtil.hashPassword(plainPassword));
        } else {
            // Учётная запись не создаётся: логин и хеш должны быть NULL одновременно.
            reader.setLogin(null);
            reader.setPasswordHash(null);
        }

        validate(reader);
        readerDao.insert(reader);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели",
                "Зарегистрирован читатель: " + reader.getFullName());
    }

    /**
     * Обновляет данные читателя. Пароль меняется только если передан новый;
     * логин по-прежнему уникален среди читателей и сотрудников.
     */
    public void updateReader(Reader reader, String newPassword) throws SQLException {
        String login = reader.getLogin();
        boolean hasLogin = login != null && !login.isBlank();

        if (hasLogin) {
            Reader existingWithLogin = readerDao.findByLogin(login);
            if (existingWithLogin != null && existingWithLogin.getReaderId() != reader.getReaderId()) {
                throw new LibraryException("Логин «" + login + "» уже занят");
            }
            if (staffDao.isLoginTaken(login)) {
                throw new LibraryException("Логин «" + login + "» уже занят сотрудником");
            }
        }

        if (newPassword != null && !newPassword.isBlank()) {
            if (!hasLogin) {
                throw new LibraryException("Для учётной записи нужен логин");
            }
            if (newPassword.length() < 6) {
                throw new LibraryException("Пароль должен быть не короче 6 символов");
            }
            reader.setPasswordHash(BCryptUtil.hashPassword(newPassword));
        } else if (!hasLogin) {
            reader.setLogin(null);
            reader.setPasswordHash(null);
        }

        validate(reader);
        readerDao.update(reader);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели",
                "Изменены данные читателя: " + reader.getFullName());
    }

    private void validate(Reader reader) {
        if (reader.getFullName() == null || reader.getFullName().isBlank()) {
            throw new LibraryException("ФИО читателя обязательно");
        }
        if (reader.getReaderType() == null || reader.getReaderType().isBlank()) {
            throw new LibraryException("Выберите категорию читателя");
        }
        if ("Студент".equals(reader.getReaderType())
                && (reader.getStudentTicket() == null || reader.getStudentTicket().isBlank())) {
            throw new LibraryException("Для студента обязателен номер студенческого билета");
        }
    }
}
