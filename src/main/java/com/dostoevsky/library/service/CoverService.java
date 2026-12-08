package com.dostoevsky.library.service;

import javafx.scene.image.Image;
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
 * и есть признак обложки. Загружать и удалять может только библиотекарь.</p>
 */
public class CoverService {

    private static final List<String> EXTENSIONS = List.of("png", "jpg", "jpeg", "webp");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path directory;

    public CoverService() {
        this(Paths.get("covers"));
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

    /** Готовая к показу картинка или null, если обложки нет. */
    public Image load(String isbn) {
        return find(isbn)
                .map(path -> new Image(path.toUri().toString(), 600, 900, true, true, true))
                .orElse(null);
    }

    /** Копирует выбранный файл в папку обложек, заменяя прежнюю. */
    public void save(String isbn, File source) throws IOException {
        Session.requireLibrarian();
        if (isbn == null || isbn.isBlank()) {
            throw new LibraryException("Не выбрана книга");
        }
        if (source == null || !source.isFile()) {
            throw new LibraryException("Файл обложки не найден");
        }
        String extension = extensionOf(source.getName());
        if (!EXTENSIONS.contains(extension)) {
            throw new LibraryException("Поддерживаются изображения PNG, JPG, JPEG и WEBP");
        }
        if (source.length() > MAX_BYTES) {
            throw new LibraryException("Файл больше 5 МБ — выберите изображение поменьше");
        }
        Files.createDirectories(directory);
        remove(isbn);
        Files.copy(source.toPath(), directory.resolve(isbn + "." + extension),
                StandardCopyOption.REPLACE_EXISTING);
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
