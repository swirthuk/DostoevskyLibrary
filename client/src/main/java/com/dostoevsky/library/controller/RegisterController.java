package com.dostoevsky.library.controller;

import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;

import com.dostoevsky.library.model.Reader;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * Самостоятельная регистрация читателя. Всегда создаёт роль «читатель»:
 * зарегистрироваться библиотекарем через этот экран невозможно.
 */
public class RegisterController {

    private final ApiClient api = ApiClient.get();

    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private Label ticketLabel;
    @FXML private TextField ticketField;
    @FXML private Label formLabel;
    @FXML private ComboBox<String> formCombo;
    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Label errorLabel;


    @FXML
    private void initialize() {
        typeCombo.setItems(FXCollections.observableArrayList(
                "Студент", "Преподаватель", "Сотрудник ВУЗа"));
        typeCombo.getSelectionModel().select("Студент");
        formCombo.setItems(FXCollections.observableArrayList("Очная", "Заочная", "Очно-заочная"));
        formCombo.getSelectionModel().select("Очная");
        typeCombo.valueProperty().addListener((obs, old, value) -> updateStudentFields(value));
        updateStudentFields(typeCombo.getValue());
    }

    private void updateStudentFields(String type) {
        boolean student = "Студент".equals(type);
        ticketField.setDisable(!student);
        formCombo.setDisable(!student);
        ticketLabel.setDisable(!student);
        formLabel.setDisable(!student);
        if (!student) {
            ticketField.clear();
        }
    }

    @FXML
    private void onSave() {
        String password = passwordField.getText();
        if (password == null || password.length() < 6) {
            showError("Пароль должен быть не короче 6 символов");
            return;
        }
        if (!password.equals(confirmField.getText())) {
            showError("Пароли не совпадают");
            return;
        }
        if (loginField.getText() == null || loginField.getText().isBlank()) {
            showError("Придумайте логин");
            return;
        }

        Reader reader = new Reader();
        reader.setFullName(text(fullNameField));
        reader.setPhone(text(phoneField));
        reader.setEmail(text(emailField));
        reader.setReaderType(typeCombo.getValue());
        reader.setStudentTicket("Студент".equals(typeCombo.getValue()) ? text(ticketField) : null);
        reader.setStudyForm("Студент".equals(typeCombo.getValue()) ? formCombo.getValue() : null);
        reader.setLogin(text(loginField));

        try {
            api.registerReaderPublic(reader, password);
            NotificationCenter.push(NotificationCenter.Kind.SUCCESS, "Регистрация",
                    "Создан аккаунт читателя " + reader.getFullName());
            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                    "Аккаунт создан. Теперь можно войти в систему.", ButtonType.OK);
            ok.setHeaderText(null);
            ok.showAndWait();
            ((Stage) fullNameField.getScene().getWindow()).close();
        } catch (ApiException e) {
            showError("Ошибка регистрации: " + e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        ((Stage) fullNameField.getScene().getWindow()).close();
    }

    private String text(TextField field) {
        String value = field.getText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
