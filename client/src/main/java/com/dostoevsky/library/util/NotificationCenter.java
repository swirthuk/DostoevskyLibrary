package com.dostoevsky.library.util;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Лента событий приложения: выдачи, возвраты, изменения каталога и справочников.
 *
 * <p>Уведомления живут в памяти текущего запуска. Контроллер добавляет событие
 * после успешного ответа сервера, интерфейс подписывается на изменения
 * и обновляет счётчик на «колокольчике».</p>
 */
public final class NotificationCenter {

    public enum Kind {
        INFO, SUCCESS, WARNING
    }

    /** Одно событие. */
    public record Notice(Kind kind, String title, String text, Instant at) {
    }

    private static final List<Notice> NOTICES = new CopyOnWriteArrayList<>();
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static int unread;

    private NotificationCenter() {
    }

    public static void push(Kind kind, String title, String text) {
        NOTICES.add(0, new Notice(kind, title, text, Instant.now()));
        unread++;
        notifyListeners();
    }

    /** Новые события сверху. */
    public static List<Notice> all() {
        return List.copyOf(NOTICES);
    }

    public static int unreadCount() {
        return unread;
    }

    public static void markAllRead() {
        if (unread != 0) {
            unread = 0;
            notifyListeners();
        }
    }

    public static void clear() {
        NOTICES.clear();
        unread = 0;
        notifyListeners();
    }

    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static void notifyListeners() {
        for (Runnable listener : new ArrayList<>(LISTENERS)) {
            listener.run();
        }
    }
}
