package com.dostoevsky.library.util;

import javafx.scene.Scene;

/** Подключение общей таблицы стилей ко всем сценам приложения. */
public final class Styles {

    private static final String STYLESHEET = "/css/app.css";

    private Styles() {
    }

    public static void apply(Scene scene) {
        var url = Styles.class.getResource(STYLESHEET);
        if (url == null) {
            System.err.println("Не найден файл стилей " + STYLESHEET);
            return;
        }
        String external = url.toExternalForm();
        if (!scene.getStylesheets().contains(external)) {
            scene.getStylesheets().add(external);
        }
    }
}
