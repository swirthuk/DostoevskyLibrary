package com.dostoevsky.library.service;

import com.dostoevsky.library.config.AppConfig;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Обложки книг.
 *
 * <p>Каждая обложка — файл в каталоге {@code covers/} с именем по ISBN:
 * {@code covers/9785389012356.png}. Схема БД не меняется: наличие файла
 * и есть признак обложки. Файлы хранит сервер, клиент получает картинку
 * по HTTP. Загружать и удалять может только библиотекарь.</p>
 */
public class CoverService {

    private static final List<String> EXTENSIONS = List.of("png", "jpg", "jpeg", "webp");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path directory;

    public CoverService() {
        this(AppConfig.coversDir());
    }

    public CoverService(Path directory) {
        this.directory = directory;
    }

    public Path getDirectory() {
        return directory;
    }

    /** Файл обложки, если он есть. */
    public Optional<Path> find(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            return Optional.empty();
        }
        for (String ext : EXTENSIONS) {
            Path candidate = directory.resolve(isbn + "." + ext);
            if (Files.isRegularFile(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    public boolean hasCover(String isbn) {
        return find(isbn).isPresent();
    }

    /** Содержимое обложки для ответа клиенту. */
    public byte[] load(String isbn) throws IOException {
        Path path = find(isbn)
                .orElseThrow(() -> new NotFoundException("У книги " + isbn + " нет обложки"));
        return Files.readAllBytes(path);
    }

    /** MIME-тип обложки по расширению файла. */
    public String contentType(String isbn) {
        return find(isbn)
                .map(path -> switch (extensionOf(path.getFileName().toString())) {
                    case "png" -> "image/png";
                    case "webp" -> "image/webp";
                    default -> "image/jpeg";
                })
                .orElse("application/octet-stream");
    }

    /** Сохраняет файл, выбранный библиотекарем на своём компьютере. */
    public void save(String isbn, File source) throws IOException {
        if (source == null || !source.isFile()) {
            throw new LibraryException("Файл обложки не найден");
        }
        save(isbn, source.getName(), Files.readAllBytes(source.toPath()));
    }

    /** Сохраняет обложку, пришедшую по HTTP (тело запроса + имя файла). */
    public void save(String isbn, String originalFileName, byte[] data) throws IOException {
        Session.requireLibrarian();
        if (isbn == null || isbn.isBlank()) {
            throw new LibraryException("Не выбрана книга");
        }
        if (data == null || data.length == 0) {
            throw new LibraryException("Файл обложки не найден");
        }
        String extension = extensionOf(originalFileName == null ? "" : originalFileName);
        if (!EXTENSIONS.contains(extension)) {
            throw new LibraryException("Поддерживаются изображения PNG, JPG, JPEG и WEBP");
        }
        if (data.length > MAX_BYTES) {
            throw new LibraryException("Файл больше 5 МБ — выберите изображение поменьше");
        }
        Files.createDirectories(directory);
        remove(isbn);
        Files.write(directory.resolve(isbn + "." + extension), data);
    }

    /** Удаляет обложку книги, если она была. */
    public void remove(String isbn) throws IOException {
        Session.requireLibrarian();
        Optional<Path> existing = find(isbn);
        if (existing.isPresent()) {
            Files.deleteIfExists(existing.get());
        }
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
