package com.dostoevsky.library;

import com.dostoevsky.library.service.Session;
import com.dostoevsky.library.service.SessionStore;
import com.dostoevsky.library.util.Fonts;
import com.dostoevsky.library.util.Styles;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Точка входа: загружает шрифты, пытается восстановить сохранённую сессию,
 * иначе открывает экран входа.
 */
public class Main extends Application {

    private static final String LOGIN_VIEW = "/fxml/login.fxml";
    private static final String SHELL_VIEW = "/fxml/main_shell.fxml";

    @Override
    public void start(Stage primaryStage) {
        Fonts.loadAll();

        Parent root;
        String title;
        if (restoreSession()) {
            root = load(SHELL_VIEW);
            title = "Библиотека им. Ф. М. Достоевского";
        } else {
            root = load(LOGIN_VIEW);
            title = "Библиотека – Вход";
        }

        if (root == null) {
            System.err.println("Критическая ошибка: не удалось загрузить главный экран.");
            return;
        }

        Scene scene = new Scene(root);
        Styles.apply(scene);
        primaryStage.setTitle(title);
        primaryStage.setScene(scene);
        com.dostoevsky.library.util.WindowSizing.applyMainSize(primaryStage);
        primaryStage.show();
    }

    /** Восстанавливает сессию, если файл цел и пользователь ещё существует. */
    private boolean restoreSession() {
        try {
            SessionStore store = new SessionStore();
            var saved = store.restore();
            if (saved.isEmpty()) {
                return false;
            }
            if (!SessionStore.stillExists(saved.get())) {
                store.clear();
                return false;
            }
            Session.start(saved.get());
            return true;
        } catch (Exception e) {
            System.err.println("Не удалось восстановить сессию: " + e.getMessage());
            return false;
        }
    }

    private Parent load(String view) {
        try {
            return new FXMLLoader(getClass().getResource(view)).load();
        } catch (Exception e) {
            System.err.println("Не удалось загрузить " + view + ": " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
