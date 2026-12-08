package com.dostoevsky.library.service;

import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.model.Hall;
import java.sql.SQLException;
import java.util.List;

/** Управление залами библиотеки. */
public class HallService {

    private final HallDao hallDao = new HallDao();

    public List<Hall> getAllHalls() throws SQLException {
        return hallDao.findAll();
    }

    public void addHall(String name) throws SQLException {
        Session.requireLibrarian();
        String normalized = normalize(name);
        boolean duplicate = hallDao.findAll().stream()
                .anyMatch(h -> normalized.equalsIgnoreCase(h.getName()));
        if (duplicate) {
            throw new LibraryException("Зал «" + normalized + "» уже существует");
        }
        Hall hall = new Hall();
        hall.setName(normalized);
        hallDao.insert(hall);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Залы",
                "Добавлен зал «" + normalized + "»");
    }

    public void renameHall(int hallId, String name) throws SQLException {
        Session.requireLibrarian();
        Hall hall = hallDao.findById(hallId);
        if (hall == null) {
            throw new LibraryException("Зал не найден");
        }
        hall.setName(normalize(name));
        hallDao.update(hall);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Залы",
                "Зал переименован в «" + hall.getName() + "»");
    }

    public void deleteHall(int hallId) throws SQLException {
        Session.requireLibrarian();
        try {
            hallDao.delete(hallId);
        } catch (SQLException e) {
            throw new LibraryException("Нельзя удалить зал: по нему есть история выдач", e);
        }
        NotificationCenter.push(NotificationCenter.Kind.WARNING, "Залы", "Зал удалён");
    }

    private String normalize(String name) {
        if (name == null || name.isBlank()) {
            throw new LibraryException("Название зала обязательно");
        }
        String trimmed = name.trim();
        if (trimmed.length() > 45) {
            throw new LibraryException("Название зала не длиннее 45 символов");
        }
        return trimmed;
    }
}
