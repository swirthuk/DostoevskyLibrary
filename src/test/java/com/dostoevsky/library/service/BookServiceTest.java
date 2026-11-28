package com.dostoevsky.library.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверки ISBN: нормализация и контрольная цифра (без обращения к БД). */
class BookServiceTest {

    @Test
    @DisplayName("Дефисы и пробелы удаляются из ISBN")
    void normalizesIsbn() {
        assertEquals("9785389012349", BookService.normalizeIsbn("978-5-389-01234-9"));
        assertEquals("9785389012349", BookService.normalizeIsbn(" 978 5389 012349 "));
        assertEquals(null, BookService.normalizeIsbn(null));
    }

    @Test
    @DisplayName("Корректный ISBN-13 принимается")
    void acceptsValidIsbn() {
        assertTrue(BookService.isValidIsbn13("9785389012349"));
        assertTrue(BookService.isValidIsbn13("9785171012403"));
    }

    @Test
    @DisplayName("Неверная контрольная цифра или длина отклоняются")
    void rejectsInvalidIsbn() {
        assertFalse(BookService.isValidIsbn13("9785389012348")); // последняя цифра неверна
        assertFalse(BookService.isValidIsbn13("978538901234"));  // 12 цифр
        assertFalse(BookService.isValidIsbn13("978538901234X"));
        assertFalse(BookService.isValidIsbn13(null));
    }
}
