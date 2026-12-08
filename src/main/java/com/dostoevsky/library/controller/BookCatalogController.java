package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.service.BookService;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.Session;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.sql.SQLException;
import java.util.List;

/**
 * Каталог книг: таблица, поиск по названию/автору, добавление,
 * редактирование и удаление (с защитой ссылочной целостности).
 */
public class BookCatalogController {

    @FXML private TextField searchField;
    @FXML private Button addButton;
    @FXML private Label statusLabel;
    @FXML private TableView<Book> bookTable;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, String> colAuthorName;
    @FXML private TableColumn<Book, Integer> colYear;
    @FXML private TableColumn<Book, String> colGenre;
    @FXML private TableColumn<Book, Integer> colAvailable;
    @FXML private TableColumn<Book, Void> colActions;

    private final CatalogService catalogService = new CatalogService();
    private final BookService bookService = new BookService();

    @FXML
    private void initialize() {
        // Колонки подстраиваются под ширину окна, а не уезжают за край.
        bookTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colAuthorName.setCellValueFactory(new PropertyValueFactory<>("authorName"));
        colYear.setCellValueFactory(new PropertyValueFactory<>("year"));
        colGenre.setCellValueFactory(new PropertyValueFactory<>("genre"));
        colAvailable.setCellValueFactory(new PropertyValueFactory<>("availableCopies"));

        addActionButtonsToTable();
        applyRolePermissions();
        com.dostoevsky.library.util.EmptyStates.apply(bookTable,
                "Ничего не найдено. Измените запрос или сбросьте фильтры.");
        loadAllBooks();
        applyPendingSearch();
    }

    /** Запрос из верхней строки поиска оболочки. */
    private void applyPendingSearch() {
        String pending = com.dostoevsky.library.util.SearchBus.take();
        if (pending != null && !pending.isBlank()) {
            searchField.setText(pending);
            onSearch();
        }
    }

    /** Читателю доступен только просмотр: управление каталогом скрыто и запрещено сервисом. */
    private void applyRolePermissions() {
        if (!Session.isLibrarian()) {
            addButton.setVisible(false);
            addButton.setManaged(false);
            colActions.setVisible(false);
        }
    }

    private void loadAllBooks() {
        try {
            List<Book> books = catalogService.getAllBooks();
            bookTable.setItems(FXCollections.observableArrayList(books));
            updateStatus(books.size(), "всего в каталоге");
        } catch (SQLException e) {
            showError("Не удалось загрузить каталог: " + e.getMessage());
        }
    }

    private void updateStatus(int count, String suffix) {
        if (statusLabel != null) {
            statusLabel.setText(count + " " + suffix);
        }
    }

    @FXML
    private void onSearch() {
        String query = searchField.getText();
        try {
            List<Book> result = catalogService.search(query);
            bookTable.setItems(FXCollections.observableArrayList(result));
            updateStatus(result.size(), "найдено");
        } catch (SQLException e) {
            showError("Ошибка поиска: " + e.getMessage());
        }
    }

    @FXML
    private void onResetSearch() {
        searchField.clear();
        loadAllBooks();
    }

    @FXML
    private void onAdd() {
        openBookForm(null);
    }

    private void openBookForm(Book book) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/book_form.fxml"));
            Parent root = loader.load();
            BookFormController controller = loader.getController();
            controller.setBook(book);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(book == null ? "Новая книга" : "Редактирование книги");
            Scene scene = new Scene(root);
            com.dostoevsky.library.util.Styles.apply(scene);
            stage.setScene(scene);
            stage.setOnHidden(e -> loadAllBooks());
            stage.showAndWait();
        } catch (Exception e) {
            showError("Не удалось открыть форму книги: " + e.getMessage());
        }
    }

    private void addActionButtonsToTable() {
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button editBtn = new Button("Изменить");
            private final Button delBtn = new Button("Удалить");
            private final HBox pane = new HBox(6, editBtn, delBtn);

            {
                editBtn.setOnAction(e -> openBookForm(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e -> deleteBook(getTableView().getItems().get(getIndex())));
                HBox.setHgrow(editBtn, Priority.ALWAYS);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });

        // Двойной клик по строке открывает карточку книги (там же загрузка обложки).
        bookTable.setRowFactory(table -> {
            TableRow<Book> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openBookCard(row.getItem());
                }
            });
            return row;
        });
    }

    private void openBookCard(Book book) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/book_card.fxml"));
            Parent root = loader.load();
            ((BookCardController) loader.getController()).setBook(book);
            Scene scene = new Scene(root);
            com.dostoevsky.library.util.Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(book.getTitle());
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception e) {
            showError("Не удалось открыть карточку книги: " + e.getMessage());
        }
    }

    private void deleteBook(Book book) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить книгу «" + book.getTitle() + "» из каталога?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(ButtonType.YES::equals).isPresent()) {
            try {
                bookService.deleteBook(book.getIsbn());
                loadAllBooks();
            } catch (LibraryException e) {
                new Alert(Alert.AlertType.WARNING, e.getMessage(), ButtonType.OK).showAndWait();
            } catch (SQLException e) {
                showError("Не удалось удалить книгу: " + e.getMessage());
            }
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
