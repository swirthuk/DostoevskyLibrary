package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Сохранение сессии: подпись, чтение, порча файла и выход. */
class SessionStoreTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Сессия сохраняется и восстанавливается")
    void savesAndRestores() {
        SessionStore store = new SessionStore(tempDir);
        AuthenticatedUser user = AuthenticatedUser.librarian(1, "admin", "Администратор Библиотеки");

        store.save(user);
        Optional<AuthenticatedUser> restored = store.restore();

        assertTrue(restored.isPresent());
        assertEquals(user.id(), restored.get().id());
        assertEquals(user.login(), restored.get().login());
        assertEquals(user.displayName(), restored.get().displayName());
        assertEquals(Role.LIBRARIAN, restored.get().role());
    }

    @Test
    @DisplayName("Подделанный файл сессии не принимается")
    void rejectsTamperedFile() throws Exception {
        SessionStore store = new SessionStore(tempDir);
        store.save(AuthenticatedUser.reader(2, "petrova", "Петрова"));

        Path file = tempDir.resolve("session.properties");
        String content = Files.readString(file).replace("petrova", "ivanov");
        Files.writeString(file, content);

        assertTrue(store.restore().isEmpty());
        assertFalse(store.hasStoredSession());
    }

    @Test
    @DisplayName("Выход удаляет сохранённую сессию")
    void clearRemovesSession() {
        SessionStore store = new SessionStore(tempDir);
        store.save(AuthenticatedUser.reader(2, "petrova", "Петрова"));
        assertTrue(store.hasStoredSession());

        store.clear();

        assertFalse(store.hasStoredSession());
        assertTrue(store.restore().isEmpty());
    }

    @Test
    @DisplayName("Без сохранённого файла восстанавливать нечего")
    void emptyWhenNothingSaved() {
        assertTrue(new SessionStore(tempDir.resolve("empty")).restore().isEmpty());
    }
}
