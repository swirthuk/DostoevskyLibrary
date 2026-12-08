package com.dostoevsky.library.service;

import com.dostoevsky.library.model.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Обложки: сохранение по ISBN, проверки формата и размера, права библиотекаря. */
class CoverServiceTest {

    @TempDir
    Path tempDir;

    private CoverService service;

    @BeforeEach
    void setUp() {
        Session.start(AuthenticatedUser.librarian(1, "admin", "Администратор"));
        service = new CoverService(tempDir);
    }

    @AfterEach
    void tearDown() {
        Session.logout();
    }

    @Test
    @DisplayName("Обложка сохраняется в covers/<ISBN>.<ext> и находится по ISBN")
    void savesCoverByIsbn() throws IOException {
        Path source = createFile("cover.png", 1024);

        service.save("9785389012356", source.toFile());

        assertTrue(service.hasCover("9785389012356"));
        assertTrue(service.find("9785389012356").isPresent());
        assertTrue(service.find("9785389012356").get().getFileName().toString()
                .equals("9785389012356.png"));
        assertFalse(service.hasCover("9785389012349"));
    }

    @Test
    @DisplayName("Новый файл заменяет прежнюю обложку")
    void replacesPreviousCover() throws IOException {
        service.save("9785389012356", createFile("first.png", 512).toFile());
        service.save("9785389012356", createFile("second.jpg", 512).toFile());

        assertTrue(service.find("9785389012356").get().getFileName().toString()
                .endsWith(".jpg"));
    }

    @Test
    @DisplayName("Удаление убирает обложку")
    void removesCover() throws IOException {
        service.save("9785389012356", createFile("cover.png", 512).toFile());

        service.remove("9785389012356");

        assertFalse(service.hasCover("9785389012356"));
        assertDoesNotThrow(() -> service.remove("9785389012356"));
    }

    @Test
    @DisplayName("Файл не-изображение отклоняется")
    void rejectsNonImage() throws IOException {
        Path bad = createFile("document.pdf", 512);
        LibraryException error = assertThrows(LibraryException.class,
                () -> service.save("9785389012356", bad.toFile()));
        assertTrue(error.getMessage().contains("PNG"));
    }

    @Test
    @DisplayName("Файл больше 5 МБ отклоняется")
    void rejectsLargeFile() throws IOException {
        Path big = createFile("big.png", 5 * 1024 * 1024 + 1024);
        LibraryException error = assertThrows(LibraryException.class,
                () -> service.save("9785389012356", big.toFile()));
        assertTrue(error.getMessage().contains("5 МБ"));
    }

    @Test
    @DisplayName("Без сессии библиотекаря загрузка запрещена")
    void requiresLibrarian() throws IOException {
        Path source = createFile("cover.png", 256);
        Session.logout();

        assertThrows(LibraryException.class, () -> service.save("9785389012356", source.toFile()));
    }

    private Path createFile(String name, int size) throws IOException {
        byte[] bytes = new byte[size];
        Path path = tempDir.resolve(name);
        Files.write(path, bytes);
        return path;
    }
}
