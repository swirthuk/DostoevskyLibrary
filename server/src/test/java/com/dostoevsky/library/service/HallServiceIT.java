package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.model.Hall;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Управление залами: добавление, переименование, защита от удаления связанного зала. */
class HallServiceIT {

    private static final String TEST_HALL = "Тестовый зал (IT)";

    private final HallService hallService = new HallService();
    private final HallDao hallDao = new HallDao();

    @BeforeEach
    void login() throws SQLException {
        Session.start(new AuthService().login("admin", "admin123"));
        removeTestHalls();
    }

    @AfterEach
    void cleanup() throws SQLException {
        removeTestHalls();
        Session.logout();
    }

    private void removeTestHalls() throws SQLException {
        for (Hall hall : hallDao.findAll()) {
            if (hall.getName().startsWith("Тестовый зал")) {
                hallDao.delete(hall.getHallId());
            }
        }
    }

    @Test
    @DisplayName("Зал добавляется и переименовывается")
    void addsAndRenamesHall() throws SQLException {
        hallService.addHall(TEST_HALL);
        Hall created = hallDao.findAll().stream()
                .filter(h -> TEST_HALL.equals(h.getName()))
                .findFirst().orElseThrow();
        assertEquals(TEST_HALL, created.getName());

        hallService.renameHall(created.getHallId(), TEST_HALL + " 2");
        assertEquals(TEST_HALL + " 2", hallDao.findById(created.getHallId()).getName());
    }

    @Test
    @DisplayName("Пустое название и дубликат отклоняются")
    void rejectsInvalidNames() throws SQLException {
        assertThrows(LibraryException.class, () -> hallService.addHall("   "));

        hallService.addHall(TEST_HALL);
        LibraryException duplicate = assertThrows(LibraryException.class,
                () -> hallService.addHall(TEST_HALL.toLowerCase()));
        assertTrue(duplicate.getMessage().contains("уже существует"));
    }

    @Test
    @DisplayName("Зал с историей выдач удалить нельзя")
    void cannotDeleteHallWithLoans() throws SQLException {
        LibraryException error = assertThrows(LibraryException.class, () -> hallService.deleteHall(1));
        assertTrue(error.getMessage().contains("Нельзя удалить"), error.getMessage());
    }

    @Test
    @DisplayName("Новый зал удаляется")
    void deletesEmptyHall() throws SQLException {
        hallService.addHall(TEST_HALL);
        Hall created = hallDao.findAll().stream()
                .filter(h -> TEST_HALL.equals(h.getName()))
                .findFirst().orElseThrow();

        hallService.deleteHall(created.getHallId());

        List<Hall> after = hallDao.findAll();
        assertTrue(after.stream().noneMatch(h -> TEST_HALL.equals(h.getName())));
    }
}
