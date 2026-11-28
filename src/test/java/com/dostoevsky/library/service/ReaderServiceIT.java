package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.ReaderDao;
import com.dostoevsky.library.model.Reader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Самостоятельная регистрация читателя и проверки учётной записи. */
class ReaderServiceIT {

    private static final String TEST_LOGIN = "it_test_reader";

    private final ReaderService readerService = new ReaderService();
    private final ReaderDao readerDao = new ReaderDao();

    @AfterEach
    void cleanup() throws SQLException {
        Reader created = readerDao.findByLogin(TEST_LOGIN);
        if (created != null) {
            readerDao.delete(created.getReaderId());
        }
        // регистрация без аккаунта не имеет логина — убираем по ФИО
        readerDao.findAll().stream()
                .filter(r -> "Без Аккаунта".equals(r.getFullName()))
                .forEach(r -> {
                    try {
                        readerDao.delete(r.getReaderId());
                    } catch (SQLException e) {
                        throw new IllegalStateException(e);
                    }
                });
        Session.logout();
    }

    @Test
    @DisplayName("Регистрация создаёт читателя с хешем пароля, а не с паролем")
    void registrationStoresHash() throws SQLException {
        Reader reader = new Reader();
        reader.setFullName("Тестов Тест Тестович");
        reader.setReaderType("Студент");
        reader.setStudentTicket("СТ-99-999");
        reader.setStudyForm("Очная");
        reader.setLogin(TEST_LOGIN);

        readerService.registerReader(reader, "secret123");

        Reader saved = readerDao.findByLogin(TEST_LOGIN);
        assertNotNull(saved);
        assertEquals("Тестов Тест Тестович", saved.getFullName());
        assertNotEquals("secret123", saved.getPasswordHash());
        assertTrue(saved.getPasswordHash().startsWith("$2"));
    }

    @Test
    @DisplayName("Занятый логин отклоняется")
    void duplicateLoginRejected() {
        Reader reader = new Reader();
        reader.setFullName("Дубль");
        reader.setReaderType("Преподаватель");
        reader.setLogin("ivanov");

        LibraryException error = assertThrows(LibraryException.class,
                () -> readerService.registerReader(reader, "secret123"));
        assertTrue(error.getMessage().contains("уже занят"));
    }

    @Test
    @DisplayName("Регистрация без пароля создаёт запись без учётной записи")
    void registrationWithoutAccount() throws SQLException {
        Reader reader = new Reader();
        reader.setFullName("Без Аккаунта");
        reader.setReaderType("Преподаватель");
        reader.setLogin(TEST_LOGIN);

        readerService.registerReader(reader, null);

        Reader saved = readerDao.findByLogin(TEST_LOGIN);
        assertNull(saved, "без пароля логин не сохраняется");
        assertTrue(readerDao.findAll().stream().anyMatch(r -> "Без Аккаунта".equals(r.getFullName())));
    }

    @Test
    @DisplayName("Поиск читателя по ФИО, логину и телефону")
    void searchesReaders() throws SQLException {
        assertEquals(1, readerService.search("Иванов").size());
        assertTrue(readerService.search("ivanov").stream().anyMatch(r -> "ivanov".equals(r.getLogin())));
        assertEquals(1, readerService.search("+7-913-100-10-03").size());
        assertTrue(readerService.search("такого-нет").isEmpty());
    }

    @Test
    @DisplayName("Редактирование читателя сохраняет изменения")
    void updateReaderSavesChanges() throws SQLException {
        Reader reader = readerDao.findByLogin("petrova");
        String oldPhone = reader.getPhone();
        try {
            reader.setPhone("+7-000-000-00-00");
            readerService.updateReader(reader, null);
            assertEquals("+7-000-000-00-00", readerDao.findByLogin("petrova").getPhone());
        } finally {
            reader.setPhone(oldPhone);
            readerService.updateReader(reader, null);
        }
    }

    @Test
    @DisplayName("Смена логина на занятый отклоняется")
    void updateReaderRejectsTakenLogin() throws SQLException {
        Reader reader = readerDao.findByLogin("petrova");
        reader.setLogin("ivanov");
        LibraryException error = assertThrows(LibraryException.class,
                () -> readerService.updateReader(reader, null));
        assertTrue(error.getMessage().contains("уже занят"));
    }

    @Test
    @DisplayName("Студенту обязателен номер билета")
    void studentRequiresTicket() {
        Reader reader = new Reader();
        reader.setFullName("Студент Без Билета");
        reader.setReaderType("Студент");

        LibraryException error = assertThrows(LibraryException.class,
                () -> readerService.registerReader(reader, null));
        assertTrue(error.getMessage().contains("студенческого билета"));
    }
}
