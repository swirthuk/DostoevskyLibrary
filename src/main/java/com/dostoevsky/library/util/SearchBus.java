package com.dostoevsky.library.util;

/**
 * Передача поискового запроса из верхней строки в каталог:
 * оболочка кладёт строку, каталог забирает её один раз при открытии.
 */
public final class SearchBus {

    private static String pending;

    private SearchBus() {
    }

    public static void put(String query) {
        pending = query;
    }

    /** Возвращает запрос и очищает его. */
    public static String take() {
        String value = pending;
        pending = null;
        return value;
    }
}
