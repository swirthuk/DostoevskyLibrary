package com.dostoevsky.library.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Лента уведомлений: порядок, счётчик непрочитанных, подписка, очистка. */
class NotificationCenterTest {

    @BeforeEach
    void clean() {
        NotificationCenter.clear();
    }

    @AfterEach
    void tearDown() {
        NotificationCenter.clear();
    }

    @Test
    @DisplayName("Новые события идут сверху, счётчик растёт")
    void pushesNewestFirst() {
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Выдача", "«Идиот» — Иванов");
        NotificationCenter.push(NotificationCenter.Kind.SUCCESS, "Возврат", "«Бесы» — Петрова");

        assertEquals(2, NotificationCenter.all().size());
        assertEquals("Возврат", NotificationCenter.all().get(0).title());
        assertEquals(2, NotificationCenter.unreadCount());
    }

    @Test
    @DisplayName("Открытие ленты сбрасывает счётчик, но события остаются")
    void markAllReadKeepsNotices() {
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог", "Добавлена книга");
        NotificationCenter.markAllRead();

        assertEquals(0, NotificationCenter.unreadCount());
        assertEquals(1, NotificationCenter.all().size());
    }

    @Test
    @DisplayName("Подписчик получает уведомление об изменениях")
    void notifiesListeners() {
        AtomicInteger calls = new AtomicInteger();
        Runnable listener = calls::incrementAndGet;
        NotificationCenter.addListener(listener);
        try {
            NotificationCenter.push(NotificationCenter.Kind.INFO, "Залы", "Добавлен зал");
            NotificationCenter.markAllRead();
            assertEquals(2, calls.get());
        } finally {
            NotificationCenter.removeListener(listener);
        }
    }

    @Test
    @DisplayName("Очистка убирает события и счётчик")
    void clearRemovesEverything() {
        NotificationCenter.push(NotificationCenter.Kind.WARNING, "Экземпляры", "Удалён экземпляр");
        NotificationCenter.clear();

        assertTrue(NotificationCenter.all().isEmpty());
        assertEquals(0, NotificationCenter.unreadCount());
    }
}
