package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.service.CatalogService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import java.sql.SQLException;
import java.util.List;

/** Карточка книги: библиография и физические экземпляры с их статусами. */
public class BookCardController {

    @FXML private Label coverLabel;
    @FXML private Label titleLabel;
    @FXML private Label authorLabel;
    @FXML private Label availabilityLabel;
    @FXML private Label isbnLabel;
    @FXML private Label yearLabel;
    @FXML private Label publisherLabel;
    @FXML private Label seriesLabel;
    @FXML private Label languageLabel;
    @FXML private Label genreLabel;
    @FXML private Label classificationLabel;
    @FXML private TableView<BookCopy> copiesTable;
    @FXML private TableColumn<BookCopy, String> colInventory;
    @FXML private TableColumn<BookCopy, String> colStatus;

    private final CatalogService catalogService = new CatalogService();

    @FXML
    private void initialize() {
        copiesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        com.dostoevsky.library.util.EmptyStates.apply(copiesTable, "Экземпляров пока нет");
        colInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setText(empty ? null : value);
                setStyle(empty || value == null ? "" : "-fx-text-fill: " + colorFor(value) + ";");
            }
        });
    }

    public void setBook(Book book) {
        coverLabel.setText(initials(book.getTitle()));
        titleLabel.setText(book.getTitle());
        authorLabel.setText(book.getAuthorName());
        isbnLabel.setText("ISBN " + book.getIsbn());
        yearLabel.setText(book.getYear() == 0 ? "—" : String.valueOf(book.getYear()));
        publisherLabel.setText(orDash(book.getPublisher()));
        seriesLabel.setText(orDash(book.getSeries()));
        languageLabel.setText(orDash(book.getLanguage()));
        genreLabel.setText(orDash(book.getGenre()));
        classificationLabel.setText(orDash(book.getClassification()));

        boolean available = book.getAvailableCopies() > 0;
        availabilityLabel.setText(available
                ? "Доступно экземпляров: " + book.getAvailableCopies()
                : "Свободных экземпляров нет");
        availabilityLabel.getStyleClass().setAll(available ? "chip-available" : "chip-unavailable-card");

        try {
            List<BookCopy> copies = catalogService.getCopiesOf(book.getIsbn());
            copiesTable.setItems(FXCollections.observableArrayList(copies));
        } catch (SQLException e) {
            copiesTable.setPlaceholder(new Label("Не удалось загрузить экземпляры"));
        }
    }

    private String colorFor(String status) {
        return switch (status) {
            case BookCopy.AVAILABLE -> "#1E4D3B";
            case BookCopy.ISSUED -> "#8A5A1E";
            case BookCopy.DAMAGED -> "#A6402F";
            default -> "#6E6A60";
        };
    }

    private String orDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private String initials(String title) {
        if (title == null || title.isBlank()) {
            return "—";
        }
        StringBuilder sb = new StringBuilder();
        for (String word : title.split("[\\s\\-—:,.]+")) {
            if (!word.isBlank() && Character.isLetter(word.charAt(0))) {
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (sb.length() == 2) {
                    break;
                }
            }
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }

    @FXML
    private void onClose() {
        ((Stage) titleLabel.getScene().getWindow()).close();
    }
}
