package com.dostoevsky.library.controller;

import java.util.function.Consumer;

/** Навигация между разделами каркаса из содержимого (обзор, карточки и т.п.). */
public final class ShellNav {

    private static Consumer<String> handler;

    private ShellNav() {
    }

    static void register(Consumer<String> newHandler) {
        handler = newHandler;
    }

    /** Открывает раздел по ключу: overview, catalog, issue, return, history, copies, readers, halls. */
    public static void go(String sectionKey) {
        if (handler != null) {
            handler.accept(sectionKey);
        }
    }
}
