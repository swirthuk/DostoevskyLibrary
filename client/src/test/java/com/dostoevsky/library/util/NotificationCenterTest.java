package com.dostoevsky.library.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Лента уведомлений: порядок событий, счётчик непрочитанных, подписка. */
class NotificationCenterTest {

    @BeforeEach
    void setUp() {
        NotificationCenter.clear();
    }

    @AfterEach
    void tearDown() {
        NotificationCenter.clear();
    }

    @Test
    @DisplayName("Новые события добавляются сверху, счётчик растёт")
    void pushesNoticesToTheTop() {
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог", "Добавлена книга");
        NotificationCenter.push(NotificationCenter.Kind.WARNING, "Залы", "Удалён зал");

        assertEquals(2, NotificationCenter.unreadCount());
        assertEquals("Залы", NotificationCenter.all().get(0).title());
        assertEquals("Каталог", NotificationCenter.all().get(1).title());
    }

    @Test
    @DisplayName("После прочтения счётчик сбрасывается, события остаются")
    void marksAllAsRead() {
        NotificationCenter.push(NotificationCenter.Kind.SUCCESS, "Выдача", "Книга выдана");

        NotificationCenter.markAllRead();

        assertEquals(0, NotificationCenter.unreadCount());
        assertEquals(1, NotificationCenter.all().size());
    }

    @Test
    @DisplayName("Подписчик узнаёт о новом событии")
    void notifiesListeners() {
        AtomicInteger calls = new AtomicInteger();
        Runnable listener = calls::incrementAndGet;
        NotificationCenter.addListener(listener);

        NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели", "Новый читатель");

        NotificationCenter.removeListener(listener);
        NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели", "Ещё один");

        assertEquals(1, calls.get());
        assertTrue(NotificationCenter.all().size() >= 2);
    }
}
