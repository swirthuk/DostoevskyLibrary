package com.dostoevsky.library.controller;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;
import com.dostoevsky.library.api.TokenStore;
import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;
import com.dostoevsky.library.session.Session;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/** Экран входа: одна форма для обеих ролей, роль определяет сервер. */
public class LoginController {

    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberCheck;
    @FXML private Label errorLabel;

    private final ApiClient api = ApiClient.get();
    private final TokenStore tokenStore = new TokenStore();

    /**
     * При открытии экрана сразу проверяем, жив ли сервер: 401 означает
     * «сервер работает, но мы не вошли», а отсутствие ответа — «не запущен».
     */
    @FXML
    private void initialize() {
        try {
            api.me();
        } catch (ApiException e) {
            if (e.isServerUnavailable()) {
                showError("Сервер не запущен. Запустите start.cmd (или start-server.cmd) "
                        + "и войдите заново.");
            }
            // 401 — это нормально: сервер ответил, просто вход ещё не выполнен
        }
    }

    @FXML
    private void onLogin() {
        hideError();
        String login = loginField.getText();
        String password = passwordField.getText();
        if (login == null || login.isBlank() || password == null || password.isEmpty()) {
            showError("Введите логин и пароль");
            return;
        }
        try {
            // проверка логина и пароля выполняется на сервере
            AuthenticatedUser user = api.login(login, password);
            Session.start(user);
            if (rememberCheck != null && rememberCheck.isSelected()) {
                tokenStore.save(api.token());
            } else {
                tokenStore.clear();
            }
            String title = user.role() == Role.LIBRARIAN
                    ? "Библиотека им. Ф. М. Достоевского — панель библиотекаря"
                    : "Библиотека им. Ф. М. Достоевского — личный кабинет";
            Navigation.openWindow("/fxml/main_shell.fxml", title);
            ((Stage) loginField.getScene().getWindow()).close();
        } catch (ApiException e) {
            Session.logout();
            api.setToken(null);
            if (e.isServerUnavailable()) {
                showError(e.getMessage());
            } else {
                showError(e.getMessage());
                passwordField.clear();
            }
        } catch (RuntimeException e) {
            Session.logout();
            showError("Не удалось открыть главный экран: " + e.getMessage());
        }
    }

    @FXML
    private void onRegister() {
        try {
            Navigation.openModal("/fxml/register.fxml", "Регистрация читателя");
        } catch (RuntimeException e) {
            showError("Не удалось открыть регистрацию: " + e.getMessage());
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
