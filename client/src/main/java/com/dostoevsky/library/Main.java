package com.dostoevsky.library;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;
import com.dostoevsky.library.api.TokenStore;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.session.Session;
import com.dostoevsky.library.util.Fonts;
import com.dostoevsky.library.util.Styles;
import com.dostoevsky.library.util.WindowSizing;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Точка входа клиента: загружает шрифты, пытается восстановить сохранённый
 * вход (спрашивает сервер «кто я по этому токену»), иначе открывает экран входа.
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
        WindowSizing.applyMainSize(primaryStage);
        primaryStage.show();
    }

    /**
     * Восстанавливает вход по сохранённому токену. Токен сам по себе ничего
     * не доказывает: клиент отправляет его серверу и получает ответ, кто это.
     */
    private boolean restoreSession() {
        TokenStore store = new TokenStore();
        String token = store.read();
        if (token == null) {
            return false;
        }
        ApiClient api = ApiClient.get();
        api.setToken(token);
        try {
            AuthenticatedUser user = api.me();
            Session.start(user);
            return true;
        } catch (ApiException e) {
            api.setToken(null);
            if (e.status() == 401) {
                store.clear();
            } else {
                System.err.println("Вход не восстановлен: " + e.getMessage());
            }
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
