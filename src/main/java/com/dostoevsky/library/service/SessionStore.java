package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Properties;

/**
 * Сохранение сессии между запусками («запомнить меня»).
 *
 * <p>Пароль не сохраняется. В домашнем каталоге пользователя лежит файл
 * {@code session.properties} с идентификатором, логином, ролью и временем входа,
 * подписанный HMAC-SHA256 случайным ключом установки ({@code session.key}).
 * Подпись защищает от простого редактирования файла, но это локальное удобство,
 * а не замена паролю: при сомнениях сессия просто удаляется.</p>
 */
public final class SessionStore {

    private static final long MAX_AGE_DAYS = 14;
    private static final String FOLDER = ".dostoevsky-library";

    private final Path directory;

    public SessionStore(Path directory) {
        this.directory = directory;
    }

    public SessionStore() {
        this(defaultDirectory());
    }

    /**
     * Домашний каталог пользователя; если он недоступен для записи
     * (например, ограниченная среда), используется папка проекта.
     */
    private static Path defaultDirectory() {
        Path home = Paths.get(System.getProperty("user.home"), FOLDER);
        try {
            Files.createDirectories(home);
            if (Files.isWritable(home)) {
                return home;
            }
        } catch (Exception ignored) {
            // переходим к запасному варианту
        }
        return Paths.get(".dostoevsky-session");
    }

    public Path getDirectory() {
        return directory;
    }

    /** Сохраняет сессию (вход выполнен успешно). */
    public void save(AuthenticatedUser user) {
        try {
            Files.createDirectories(directory);
            Properties props = new Properties();
            props.setProperty("id", String.valueOf(user.id()));
            props.setProperty("login", user.login() == null ? "" : user.login());
            props.setProperty("name", user.displayName() == null ? "" : user.displayName());
            props.setProperty("role", user.role().name());
            props.setProperty("issuedAt", String.valueOf(Instant.now().toEpochMilli()));

            String payload = payload(props);
            props.setProperty("signature", sign(payload, key()));

            try (OutputStream out = Files.newOutputStream(directory.resolve("session.properties"))) {
                props.store(out, "Dostoevsky Library session");
            }
        } catch (Exception e) {
            System.err.println("Не удалось сохранить сессию: " + e.getMessage());
        }
    }

    /** Читает и проверяет сохранённую сессию. */
    public Optional<AuthenticatedUser> restore() {
        Path file = directory.resolve("session.properties");
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (InputStream in = Files.newInputStream(file)) {
            Properties props = new Properties();
            props.load(in);

            String stored = props.getProperty("signature");
            if (stored == null || !stored.equals(sign(payload(props), key()))) {
                clear();
                return Optional.empty();
            }
            long issuedAt = Long.parseLong(props.getProperty("issuedAt", "0"));
            if (Instant.now().toEpochMilli() - issuedAt > MAX_AGE_DAYS * 24 * 3600 * 1000) {
                clear();
                return Optional.empty();
            }
            int id = Integer.parseInt(props.getProperty("id"));
            String login = props.getProperty("login", "");
            String name = props.getProperty("name", "");
            Role role = Role.valueOf(props.getProperty("role"));
            return Optional.of(new AuthenticatedUser(id, login, name, role));
        } catch (Exception e) {
            clear();
            return Optional.empty();
        }
    }

    /** Удаляет сохранённую сессию (выход из аккаунта). */
    public void clear() {
        try {
            Files.deleteIfExists(directory.resolve("session.properties"));
        } catch (IOException e) {
            System.err.println("Не удалось удалить сессию: " + e.getMessage());
        }
    }

    public boolean hasStoredSession() {
        return Files.isRegularFile(directory.resolve("session.properties"));
    }

    private String payload(Properties props) {
        return props.getProperty("id", "") + "|" + props.getProperty("login", "") + "|"
                + props.getProperty("name", "") + "|" + props.getProperty("role", "") + "|"
                + props.getProperty("issuedAt", "");
    }

    private byte[] key() throws IOException {
        Path keyFile = directory.resolve("session.key");
        if (Files.isRegularFile(keyFile)) {
            return HexFormat.of().parseHex(Files.readString(keyFile).trim());
        }
        Files.createDirectories(directory);
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        Files.writeString(keyFile, HexFormat.of().formatHex(key));
        return key;
    }

    private String sign(String payload, byte[] key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    /** Проверка, что пользователь из сохранённой сессии всё ещё существует. */
    public static boolean stillExists(AuthenticatedUser user) {
        try {
            if (user.role() == Role.LIBRARIAN) {
                var staff = new com.dostoevsky.library.dao.LibraryStaffDao().findById(user.id());
                return staff != null && staff.getLogin().equals(user.login());
            }
            var reader = new com.dostoevsky.library.dao.ReaderDao().findById(user.id());
            return reader != null && user.login() != null && user.login().equals(reader.getLogin());
        } catch (Exception e) {
            return false;
        }
    }
}
