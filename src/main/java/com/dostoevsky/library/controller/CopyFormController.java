package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.service.BookService;
import com.dostoevsky.library.service.LibraryException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.sql.SQLException;
import java.util.List;

/** Форма нового экземпляра: книга, инвентарный номер, начальный статус. */
public class CopyFormController {

    @FXML private ComboBox<Book> bookCombo;
    @FXML private TextField inventoryField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private Label errorLabel;

    private final BookService bookService = new BookService();

    @FXML
    private void initialize() {
        try {
            List<Book> books = bookService.getAllBooks();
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
        } catch (SQLException e) {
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
            bookService.addCopy(copy);
            close();
        } catch (LibraryException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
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
