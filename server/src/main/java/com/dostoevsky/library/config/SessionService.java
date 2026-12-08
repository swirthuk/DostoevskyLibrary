package com.dostoevsky.library.config;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.util.Json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Действующие сессии сервера: «токен → пользователь».
 *
 * <p>После входа сервер выдаёт клиенту случайный токен. Клиент прикладывает его
 * к каждому запросу, а сервер по токену узнаёт, кто это. Токены живут
 * {@code session.days} дней и сохраняются в файл, чтобы вход пережил перезапуск
 * сервера («Запомнить меня» на стороне клиента).</p>
 *
 * <p>Таблица в БД для этого не нужна — схема остаётся неизменной.</p>
 */
public class SessionService {

    /** То, что хранится в памяти и в файле. */
    public static class StoredSession {
        public String token;
        public AuthenticatedUser user;
        public long expiresAt;
    }

    private final Path file;
    private final long ttlMillis;
    private final Map<String, StoredSession> sessions = new ConcurrentHashMap<>();

    public SessionService(Path file, int days) {
        this.file = file;
        this.ttlMillis = days * 24L * 60 * 60 * 1000;
        load();
    }

    /** Создаёт новую сессию и возвращает токен. */
    public synchronized String open(AuthenticatedUser user) {
        StoredSession stored = new StoredSession();
        stored.token = UUID.randomUUID().toString();
        stored.user = user;
        stored.expiresAt = System.currentTimeMillis() + ttlMillis;
        sessions.put(stored.token, stored);
        save();
        return stored.token;
    }

    /** Пользователь по токену; пусто, если токен неизвестен или истёк. */
    public Optional<AuthenticatedUser> find(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        StoredSession stored = sessions.get(token);
        if (stored == null) {
            return Optional.empty();
        }
        if (stored.expiresAt < System.currentTimeMillis()) {
            sessions.remove(token);
            save();
            return Optional.empty();
        }
        return Optional.of(stored.user);
    }

    /** Выход: токен перестаёт действовать. */
    public synchronized void close(String token) {
        if (token != null && sessions.remove(token) != null) {
            save();
        }
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            List<StoredSession> list = Json.readList(json, StoredSession.class);
            long now = System.currentTimeMillis();
            for (StoredSession stored : list) {
                if (stored.token != null && stored.user != null && stored.expiresAt > now) {
                    sessions.put(stored.token, stored);
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Не удалось прочитать сессии из " + file + ": " + e.getMessage());
        }
    }

    private void save() {
        try {
            Files.writeString(file, Json.write(new ArrayList<>(sessions.values())),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Не удалось сохранить сессии в " + file + ": " + e.getMessage());
        }
    }
}
