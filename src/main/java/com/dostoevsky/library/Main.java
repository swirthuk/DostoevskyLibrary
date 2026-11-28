package com.dostoevsky.library;

import com.dostoevsky.library.util.Fonts;
import com.dostoevsky.library.util.Styles;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Точка входа приложения: загружает шрифты и открывает экран входа.
 */
public class Main extends Application {

    private static final String LOGIN_VIEW = "/fxml/login.fxml";
    private static final String SHELL_VIEW = "/fxml/main_shell.fxml";

    @Override
    public void start(Stage primaryStage) {
        Fonts.loadAll();

        Parent root = null;
        String title = "Библиотека им. Ф. М. Достоевского";
        try {
            root = new FXMLLoader(getClass().getResource(LOGIN_VIEW)).load();
            title = "Библиотека – Вход";
        } catch (Exception e) {
            System.err.println("Не удалось загрузить экран входа, открываю рабочую область:");
            e.printStackTrace();
        }

        if (root == null) {
            try {
                root = new FXMLLoader(getClass().getResource(SHELL_VIEW)).load();
            } catch (Exception ex) {
                System.err.println("Критическая ошибка: не удалось загрузить главный экран.");
                ex.printStackTrace();
                return;
            }
        }

        Scene scene = new Scene(root);
        Styles.apply(scene);
        primaryStage.setTitle(title);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
