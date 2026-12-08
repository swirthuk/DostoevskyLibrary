package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.CoverService;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/** Карточка книги: библиография, обложка и физические экземпляры. */
public class BookCardController {

    @FXML private Label coverLabel;
    @FXML private javafx.scene.layout.StackPane coverPane;
    @FXML private Button uploadCoverButton;
    @FXML private Button removeCoverButton;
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
    private final CoverService coverService = new CoverService();

    private Book book;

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

        boolean librarian = Session.isLibrarian();
        uploadCoverButton.setVisible(librarian);
        uploadCoverButton.setManaged(librarian);
        removeCoverButton.setVisible(librarian);
        removeCoverButton.setManaged(librarian);
    }

    public void setBook(Book book) {
        this.book = book;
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

        refreshCover();

        try {
            List<BookCopy> copies = catalogService.getCopiesOf(book.getIsbn());
            copiesTable.setItems(FXCollections.observableArrayList(copies));
        } catch (SQLException e) {
            copiesTable.setPlaceholder(new Label("Не удалось загрузить экземпляры"));
        }
    }

    private void refreshCover() {
        Image image = coverService.load(book.getIsbn());
        boolean hasImage = image != null;

        coverPane.getChildren().removeIf(node -> node instanceof ImageView);
        coverLabel.setVisible(!hasImage);
        coverLabel.setText(hasImage ? "" : initials(book.getTitle()));
        if (hasImage) {
            coverPane.getChildren().add(
                    com.dostoevsky.library.util.ImageFitting.fill(image, 150, 200));
        }
        removeCoverButton.setDisable(!hasImage);
    }

    @FXML
    private void onUploadCover() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Обложка для «" + book.getTitle() + "»");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Изображения", "*.png", "*.jpg", "*.jpeg", "*.webp"));
        File file = chooser.showOpenDialog(titleLabel.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            coverService.save(book.getIsbn(), file);
            refreshCover();
        } catch (LibraryException e) {
            alert(Alert.AlertType.WARNING, e.getMessage());
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Не удалось сохранить обложку: " + e.getMessage());
        }
    }

    @FXML
    private void onRemoveCover() {
        try {
            coverService.remove(book.getIsbn());
            refreshCover();
        } catch (LibraryException e) {
            alert(Alert.AlertType.WARNING, e.getMessage());
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Не удалось удалить обложку: " + e.getMessage());
        }
    }

    private void alert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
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
