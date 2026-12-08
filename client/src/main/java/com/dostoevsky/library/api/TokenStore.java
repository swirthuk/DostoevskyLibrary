package com.dostoevsky.library.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Токен входа, сохранённый на компьютере пользователя («Запомнить меня»).
 *
 * <p>Сам токен ничего не значит без сервера: сервер по нему находит сессию
 * и понимает, кто вошёл. Поэтому подписывать файл не нужно — в отличие
 * от прежней схемы, где клиент хранил и проверял вход самостоятельно.</p>
 */
public class TokenStore {

    private static final String FILE_NAME = "token.txt";

    private final Path directory;

    public TokenStore() {
        this(chooseDirectory());
    }

    public TokenStore(Path directory) {
        this.directory = directory;
    }

    public Path getDirectory() {
        return directory;
    }

    /** Сохраняет токен; при ошибке записи вход просто не запомнится. */
    public void save(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve(FILE_NAME), token, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Не удалось сохранить вход: " + e.getMessage());
        }
    }

    /** Сохранённый токен или null. */
    public String read() {
        Path file = directory.resolve(FILE_NAME);
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            String token = Files.readString(file, StandardCharsets.UTF_8).trim();
            return token.isEmpty() ? null : token;
        } catch (IOException e) {
            return null;
        }
    }

    /** Забыть сохранённый вход. */
    public void clear() {
        try {
            Files.deleteIfExists(directory.resolve(FILE_NAME));
        } catch (IOException e) {
            System.err.println("Не удалось удалить сохранённый вход: " + e.getMessage());
        }
    }

    private static Path chooseDirectory() {
        Path home = Paths.get(System.getProperty("user.home"), ".dostoevsky-library");
        try {
            Files.createDirectories(home);
            return home;
        } catch (IOException e) {
            // домашний каталог может быть недоступен на запись — храним рядом с приложением
            return Paths.get(".dostoevsky-session");
        }
    }
}
