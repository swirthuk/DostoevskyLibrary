package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;
import com.dostoevsky.library.service.AuthService;
import com.dostoevsky.library.service.Session;
import com.dostoevsky.library.service.SessionStore;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.sql.SQLException;

/** Экран входа: одна форма для обеих ролей, роль определяется по учётной записи. */
public class LoginController {

    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private CheckBox rememberCheck;
    @FXML private Label errorLabel;

    private final AuthService authService = new AuthService();
    private final SessionStore sessionStore = new SessionStore();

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
            AuthenticatedUser user = authService.login(login, password);
            if (user == null) {
                showError("Неверный логин или пароль");
                passwordField.clear();
                return;
            }
            Session.start(user);
            if (rememberCheck != null && rememberCheck.isSelected()) {
                sessionStore.save(user);
            } else {
                sessionStore.clear();
            }
            String title = user.role() == Role.LIBRARIAN
                    ? "Библиотека им. Ф. М. Достоевского — панель библиотекаря"
                    : "Библиотека им. Ф. М. Достоевского — личный кабинет";
            Navigation.openWindow("/fxml/main_shell.fxml", title);
            ((Stage) loginField.getScene().getWindow()).close();
        } catch (SQLException e) {
            Session.logout();
            showError("Не удалось подключиться к базе данных: " + e.getMessage());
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
