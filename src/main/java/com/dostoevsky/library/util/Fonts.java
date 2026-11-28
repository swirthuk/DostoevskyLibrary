package com.dostoevsky.library.util;

import javafx.scene.text.Font;
import java.io.InputStream;
import java.util.List;

/**
 * Локальные шрифты приложения (кириллица): IBM Plex Serif для заголовков,
 * IBM Plex Sans для интерфейса. Файлы лежат в resources/fonts.
 */
public final class Fonts {

    private static final List<String> FILES = List.of(
            "/fonts/IBMPlexSerif-Regular.ttf",
            "/fonts/IBMPlexSerif-SemiBold.ttf",
            "/fonts/IBMPlexSans-Regular.ttf",
            "/fonts/IBMPlexSans-Medium.ttf",
            "/fonts/IBMPlexSans-SemiBold.ttf");

    private static boolean loaded;

    private Fonts() {
    }

    /** Загружает шрифты один раз за запуск. */
    public static synchronized void loadAll() {
        if (loaded) {
            return;
        }
        for (String file : FILES) {
            try (InputStream is = Fonts.class.getResourceAsStream(file)) {
                if (is == null) {
                    System.err.println("Шрифт не найден: " + file);
                    continue;
                }
                Font.loadFont(is, 13);
            } catch (Exception e) {
                System.err.println("Не удалось загрузить шрифт " + file + ": " + e.getMessage());
            }
        }
        loaded = true;
    }
}
