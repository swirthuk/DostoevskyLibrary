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
 * Карточка читателя: регистрация библиотекарем и редактирование.
 * Учётная запись создаётся только при явной отметке и всегда с ролью читателя.
 */
public class ReaderFormController {

    private final ApiClient api = ApiClient.get();

    @FXML private TextField fullNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private Label ticketLabel;
    @FXML private TextField ticketField;
    @FXML private Label formLabel;
    @FXML private ComboBox<String> formCombo;
    @FXML private CheckBox accountCheck;
    @FXML private Label loginLabel;
    @FXML private TextField loginField;
    @FXML private Label passwordLabel;
    @FXML private PasswordField passwordField;
    @FXML private Label confirmLabel;
    @FXML private PasswordField confirmField;
    @FXML private Label errorLabel;

    private Reader editing;

    @FXML
    private void initialize() {
        typeCombo.setItems(FXCollections.observableArrayList(
                "Студент", "Преподаватель", "Сотрудник ВУЗа"));
        typeCombo.getSelectionModel().select("Студент");
        formCombo.setItems(FXCollections.observableArrayList("Очная", "Заочная", "Очно-заочная"));
        formCombo.getSelectionModel().select("Очная");

        typeCombo.valueProperty().addListener((obs, old, value) -> updateStudentFields(value));
        accountCheck.selectedProperty().addListener((obs, old, value) -> updateAccountFields(value));

        updateStudentFields(typeCombo.getValue());
        updateAccountFields(false);
    }

    /** null — регистрация нового читателя, иначе редактирование. */
    public void setReader(Reader reader) {
        this.editing = reader;
        if (reader == null) {
            return;
        }
        fullNameField.setText(reader.getFullName());
        phoneField.setText(reader.getPhone());
        emailField.setText(reader.getEmail());
        typeCombo.getSelectionModel().select(reader.getReaderType());
        ticketField.setText(reader.getStudentTicket());
        if (reader.getStudyForm() != null) {
            formCombo.getSelectionModel().select(reader.getStudyForm());
        }
        boolean hasAccount = reader.getLogin() != null;
        accountCheck.setSelected(hasAccount);
        loginField.setText(reader.getLogin());
        updateAccountFields(hasAccount);
    }

    private void updateStudentFields(String type) {
        boolean student = "Студент".equals(type);
        ticketField.setDisable(!student);
        formCombo.setDisable(!student);
        ticketLabel.setDisable(!student);
        formLabel.setDisable(!student);
    }

    private void updateAccountFields(boolean enabled) {
        loginField.setDisable(!enabled);
        passwordField.setDisable(!enabled);
        confirmField.setDisable(!enabled);
        loginLabel.setDisable(!enabled);
        passwordLabel.setDisable(!enabled);
        confirmLabel.setDisable(!enabled);
        if (!enabled) {
            loginField.clear();
            passwordField.clear();
            confirmField.clear();
        }
    }

    @FXML
    private void onSave() {
        hideError();
        boolean account = accountCheck.isSelected();
        String password = passwordField.getText();

        if (account) {
            if (loginField.getText() == null || loginField.getText().isBlank()) {
                showError("Для учётной записи нужен логин");
                return;
            }
            if (password != null && !password.isEmpty()) {
                if (password.length() < 6) {
                    showError("Пароль должен быть не короче 6 символов");
                    return;
                }
                if (!password.equals(confirmField.getText())) {
                    showError("Пароли не совпадают");
                    return;
                }
            } else if (editing == null) {
                showError("Задайте пароль для новой учётной записи");
                return;
            }
        }

        Reader reader = editing == null ? new Reader() : editing;
        reader.setFullName(text(fullNameField));
        reader.setPhone(text(phoneField));
        reader.setEmail(text(emailField));
        reader.setReaderType(typeCombo.getValue());
        boolean student = "Студент".equals(typeCombo.getValue());
        reader.setStudentTicket(student ? text(ticketField) : null);
        reader.setStudyForm(student ? formCombo.getValue() : null);
        reader.setLogin(account ? text(loginField) : null);

        try {
            String newPassword = account && password != null && !password.isEmpty() ? password : null;
            if (editing == null) {
                api.registerReader(reader, account ? newPassword : null);
                NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели",
                        "Зарегистрирован читатель " + reader.getFullName());
            } else {
                api.updateReader(reader, newPassword);
                NotificationCenter.push(NotificationCenter.Kind.INFO, "Читатели",
                        "Изменены данные читателя " + reader.getFullName());
            }
            close();
        } catch (ApiException e) {
            showError("Ошибка сохранения: " + e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private String text(TextField field) {
        String value = field.getText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void close() {
        ((Stage) fullNameField.getScene().getWindow()).close();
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
