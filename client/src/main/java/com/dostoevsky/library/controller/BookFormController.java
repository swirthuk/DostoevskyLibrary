package com.dostoevsky.library.controller;

import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;

import com.dostoevsky.library.model.Author;
import com.dostoevsky.library.model.Book;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.List;

/**
 * Форма создания и редактирования книги.
 * При редактировании ISBN менять нельзя: это первичный ключ.
 */
public class BookFormController {

    private final ApiClient api = ApiClient.get();

    @FXML private TextField isbnField;
    @FXML private TextField titleField;
    @FXML private ComboBox<Author> authorCombo;
    @FXML private TextField yearField;
    @FXML private TextField publisherField;
    @FXML private TextField seriesField;
    @FXML private ComboBox<String> languageCombo;
    @FXML private TextField genreField;
    @FXML private TextField classificationField;
    @FXML private Label errorLabel;

    private Book editingBook;

    @FXML
    private void initialize() {
        try {
            List<Author> authors = api.getAllAuthors();
            authorCombo.setItems(FXCollections.observableArrayList(authors));
            authorCombo.setCellFactory(lv -> new ListCell<>() {
                @Override protected void updateItem(Author item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getFullName());
                }
            });
            authorCombo.setButtonCell(new ListCell<>() {
                @Override protected void updateItem(Author item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getFullName());
                }
            });
        } catch (ApiException e) {
            showError("Не удалось загрузить авторов: " + e.getMessage());
        }
        languageCombo.setItems(FXCollections.observableArrayList(
                "Русский", "Английский", "Немецкий", "Французский"));
        languageCombo.getSelectionModel().select("Русский");
    }

    /** null — режим добавления, иначе редактирование. */
    public void setBook(Book book) {
        this.editingBook = book;
        if (book == null) {
            return;
        }
        isbnField.setText(book.getIsbn());
        isbnField.setDisable(true);
        titleField.setText(book.getTitle());
        yearField.setText(book.getYear() == 0 ? "" : String.valueOf(book.getYear()));
        publisherField.setText(book.getPublisher());
        seriesField.setText(book.getSeries());
        languageCombo.getSelectionModel().select(book.getLanguage());
        genreField.setText(book.getGenre());
        classificationField.setText(book.getClassification());
        authorCombo.getSelectionModel().select(
                authorCombo.getItems().stream()
                        .filter(a -> a.getAuthorId() == book.getAuthorId())
                        .findFirst().orElse(null));
    }

    @FXML
    private void onSave() {
        try {
            Book book = editingBook == null ? new Book() : editingBook;
            book.setIsbn(isbnField.getText());
            book.setTitle(titleField.getText());
            book.setYear(parseYear(yearField.getText()));
            book.setPublisher(emptyToNull(publisherField.getText()));
            book.setSeries(emptyToNull(seriesField.getText()));
            book.setLanguage(languageCombo.getSelectionModel().getSelectedItem());
            book.setGenre(emptyToNull(genreField.getText()));
            book.setClassification(emptyToNull(classificationField.getText()));
            Author author = authorCombo.getSelectionModel().getSelectedItem();
            book.setAuthorId(author == null ? 0 : author.getAuthorId());

            if (editingBook == null) {
                api.addBook(book);
                NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог",
                        "Добавлена книга «" + book.getTitle() + "»");
            } else {
                api.updateBook(book);
                NotificationCenter.push(NotificationCenter.Kind.INFO, "Каталог",
                        "Изменена книга «" + book.getTitle() + "»");
            }
            closeWindow();
        } catch (ApiException e) {
            showError("Ошибка сохранения: " + e.getMessage());
        }
    }

    private int parseYear(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ApiException(400, "Год издания должен быть числом");
        }
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @FXML
    private void onCancel() {
        closeWindow();
    }

    private void closeWindow() {
        ((Stage) titleField.getScene().getWindow()).close();
    }

    private void showError(String message) {
        if (errorLabel != null) {
            errorLabel.setText(message);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        } else {
            Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
            alert.setHeaderText(null);
            alert.showAndWait();
        }
    }
}
