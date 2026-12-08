package com.dostoevsky.library.controller;

import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.util.List;

/** Форма нового экземпляра: книга, инвентарный номер, начальный статус. */
public class CopyFormController {

    private final ApiClient api = ApiClient.get();

    @FXML private ComboBox<Book> bookCombo;
    @FXML private TextField inventoryField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Label errorLabel;


    @FXML
    private void initialize() {
        try {
            List<Book> books = api.getAllBooks();
            bookCombo.setItems(FXCollections.observableArrayList(books));
            bookCombo.setCellFactory(lv -> new ListCell<>() {
                @Override protected void updateItem(Book item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getTitle() + " (" + item.getIsbn() + ")");
                }
            });
            bookCombo.setButtonCell(new ListCell<>() {
                @Override protected void updateItem(Book item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item.getTitle() + " (" + item.getIsbn() + ")");
                }
            });
            if (!books.isEmpty()) {
                bookCombo.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            showError("Не удалось загрузить книги: " + e.getMessage());
        }
        statusCombo.setItems(FXCollections.observableArrayList(
                BookCopy.AVAILABLE, BookCopy.DAMAGED, BookCopy.WRITTEN_OFF));
        statusCombo.getSelectionModel().select(BookCopy.AVAILABLE);
    }

    @FXML
    private void onSave() {
        Book book = bookCombo.getSelectionModel().getSelectedItem();
        if (book == null) {
            showError("Выберите книгу");
            return;
        }
        try {
            BookCopy copy = new BookCopy();
            copy.setIsbn(book.getIsbn());
            copy.setInventoryNumber(inventoryField.getText());
            copy.setStatus(statusCombo.getSelectionModel().getSelectedItem());
            api.addCopy(copy);
            NotificationCenter.push(NotificationCenter.Kind.INFO, "Экземпляры",
                    "Добавлен экземпляр " + copy.getInventoryNumber());
            close();
        } catch (ApiException e) {
            showError("Ошибка сохранения: " + e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) inventoryField.getScene().getWindow()).close();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
