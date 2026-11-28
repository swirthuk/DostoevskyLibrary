package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.BookService;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.LoanService;
import javafx.beans.property.SimpleStringProperty;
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
import java.util.ArrayList;
import java.util.List;

/** Экземпляры фонда: инвентарные номера, статусы, добавление и удаление. */
public class CopiesController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<BookCopy> copiesTable;
    @FXML private TableColumn<BookCopy, String> colInventory;
    @FXML private TableColumn<BookCopy, String> colBook;
    @FXML private TableColumn<BookCopy, String> colIsbn;
    @FXML private TableColumn<BookCopy, String> colStatus;
    @FXML private TableColumn<BookCopy, Void> colActions;
    @FXML private Label countLabel;
    @FXML private Label feedbackLabel;

    private final CatalogService catalogService = new CatalogService();
    private final BookService bookService = new BookService();
    private final LoanService loanService = new LoanService();

    @FXML
    private void initialize() {
        copiesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        com.dostoevsky.library.util.EmptyStates.apply(copiesTable,
                "Экземпляры не найдены. Измените запрос или фильтр статуса.");
        colInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
                setStyle(empty || value == null ? "" : "-fx-text-fill: " + colorFor(value) + ";");
            }
        });
        addActionsColumn();

        List<String> filters = new ArrayList<>(List.of("Все статусы",
                BookCopy.AVAILABLE, BookCopy.ISSUED, BookCopy.DAMAGED, BookCopy.WRITTEN_OFF));
        statusFilter.setItems(FXCollections.observableArrayList(filters));
        statusFilter.getSelectionModel().selectFirst();

        load();
    }

    private String colorFor(String status) {
        return switch (status) {
            case BookCopy.AVAILABLE -> "#1E4D3B";
            case BookCopy.ISSUED -> "#8A5A1E";
            case BookCopy.DAMAGED -> "#A6402F";
            default -> "#6E6A60";
        };
    }

    private void addActionsColumn() {
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button statusBtn = new Button("Статус");
            private final Button historyBtn = new Button("История");
            private final Button deleteBtn = new Button("Удалить");
            private final HBox box = new HBox(6, statusBtn, historyBtn, deleteBtn);

            {
                statusBtn.getStyleClass().add("quiet");
                historyBtn.getStyleClass().add("quiet");
                deleteBtn.getStyleClass().add("danger");
                statusBtn.setOnAction(e -> changeStatus(getTableView().getItems().get(getIndex())));
                historyBtn.setOnAction(e -> showHistory(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> deleteCopy(getTableView().getItems().get(getIndex())));
                HBox.setHgrow(statusBtn, Priority.ALWAYS);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    /** История выдач конкретного экземпляра. */
    private void showHistory(BookCopy copy) {
        try {
            List<Loan> loans = loanService.getHistoryByCopy(copy.getCopyId());

            TableView<Loan> table = new TableView<>();
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

            TableColumn<Loan, String> book = new TableColumn<>("КНИГА");
            book.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
            TableColumn<Loan, String> reader = new TableColumn<>("ЧИТАТЕЛЬ");
            reader.setCellValueFactory(new PropertyValueFactory<>("readerName"));
            TableColumn<Loan, String> issued = new TableColumn<>("ВЫДАНА");
            issued.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                    cell.getValue().getIssueDate() == null ? "" : cell.getValue().getIssueDate().toString()));
            TableColumn<Loan, String> planned = new TableColumn<>("СРОК");
            planned.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                    cell.getValue().getPlannedReturnDate() == null ? "" : cell.getValue().getPlannedReturnDate().toString()));
            TableColumn<Loan, String> returned = new TableColumn<>("ВОЗВРАЩЕНА");
            returned.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                    cell.getValue().getActualReturnDate() == null ? "—" : cell.getValue().getActualReturnDate().toString()));

            table.getColumns().addAll(List.of(book, reader, issued, planned, returned));
            table.setItems(FXCollections.observableArrayList(loans));
            com.dostoevsky.library.util.EmptyStates.apply(table, "По этому экземпляру ещё не было выдач");

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("История экземпляра");
            dialog.setHeaderText(copy.getInventoryNumber() + " — " + copy.getBookTitle());
            dialog.getDialogPane().setContent(table);
            dialog.getDialogPane().setPrefSize(760, 420);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.setOnShown(e -> com.dostoevsky.library.util.Styles.apply(
                    dialog.getDialogPane().getScene()));
            dialog.showAndWait();
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить историю: " + e.getMessage(), false);
        }
    }

    private void load() {
        try {
            String query = searchField.getText();
            String status = statusFilter.getValue();
            List<BookCopy> copies = catalogService.getAllCopies().stream()
                    .filter(c -> query == null || query.isBlank()
                            || contains(c.getInventoryNumber(), query)
                            || contains(c.getBookTitle(), query)
                            || contains(c.getIsbn(), query))
                    .filter(c -> status == null || "Все статусы".equals(status) || status.equals(c.getStatus()))
                    .toList();
            copiesTable.setItems(FXCollections.observableArrayList(copies));
            countLabel.setText(copies.size() + " экземпляров");
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить экземпляры: " + e.getMessage(), false);
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query.trim().toLowerCase());
    }

    @FXML
    private void onSearch() {
        load();
    }

    @FXML
    private void onReset() {
        searchField.clear();
        statusFilter.getSelectionModel().selectFirst();
        load();
    }

    @FXML
    private void onAdd() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/copy_form.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);
            com.dostoevsky.library.util.Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Новый экземпляр");
            stage.setScene(scene);
            stage.setOnHidden(e -> load());
            stage.showAndWait();
        } catch (Exception e) {
            setFeedback("Не удалось открыть форму: " + e.getMessage(), false);
        }
    }

    private void changeStatus(BookCopy copy) {
        ChoiceDialog<String> dialog = new ChoiceDialog<>(copy.getStatus(),
                BookCopy.AVAILABLE, BookCopy.ISSUED, BookCopy.DAMAGED, BookCopy.WRITTEN_OFF);
        dialog.setTitle("Статус экземпляра");
        dialog.setHeaderText(copy.getInventoryNumber() + " — " + copy.getBookTitle());
        dialog.setContentText("Новый статус:");
        dialog.showAndWait().ifPresent(status -> {
            try {
                bookService.changeCopyStatus(copy.getCopyId(), status);
                setFeedback("Статус «" + copy.getInventoryNumber() + "» изменён на «" + status + "»", true);
                load();
            } catch (LibraryException e) {
                setFeedback(e.getMessage(), false);
            } catch (SQLException e) {
                setFeedback("Ошибка: " + e.getMessage(), false);
            }
        });
    }

    private void deleteCopy(BookCopy copy) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить экземпляр " + copy.getInventoryNumber() + "?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(ButtonType.YES::equals).isPresent()) {
            try {
                bookService.deleteCopy(copy.getCopyId());
                setFeedback("Экземпляр " + copy.getInventoryNumber() + " удалён", true);
                load();
            } catch (LibraryException e) {
                setFeedback(e.getMessage(), false);
            } catch (SQLException e) {
                setFeedback("Ошибка: " + e.getMessage(), false);
            }
        }
    }

    private void setFeedback(String message, boolean success) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-ok", "feedback-error");
        feedbackLabel.getStyleClass().add(success ? "feedback-ok" : "feedback-error");
    }
}
