package com.dostoevsky.library.controller;

import com.dostoevsky.library.api.ApiClient;

import com.dostoevsky.library.util.Styles;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;

/** Открытие экранов приложения — в одном месте, со общей таблицей стилей. */
public final class Navigation {

    private Navigation() {
    }

    /** Открывает экран в новом обычном окне и возвращает его. */
    public static Stage openWindow(String fxmlPath, String title) {
        try {
            Parent root = new FXMLLoader(Navigation.class.getResource(fxmlPath)).load();
            Scene scene = new Scene(root);
            Styles.apply(scene);
            Stage stage = new Stage();
            stage.setTitle(title);
            stage.setScene(scene);
            com.dostoevsky.library.util.WindowSizing.applyMainSize(stage);
            stage.show();
            return stage;
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось открыть экран " + fxmlPath, e);
        }
    }

    /** Открывает экран модально (форма ожидает закрытия). */
    public static Stage openModal(String fxmlPath, String title) {
        try {
            Parent root = new FXMLLoader(Navigation.class.getResource(fxmlPath)).load();
            Scene scene = new Scene(root);
            Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(title);
            stage.setScene(scene);
            com.dostoevsky.library.util.WindowSizing.center(stage);
            stage.show();
            return stage;
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось открыть форму " + fxmlPath, e);
        }
    }

    /** Экран входа — используется при выходе из аккаунта. */
    public static void openLogin() {
        openWindow("/fxml/login.fxml", "Библиотека – Вход");
    }
}
