package com.dostoevsky.library.controller;

import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;
import com.dostoevsky.library.session.Session;

import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.model.Reader;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import java.time.LocalDate;
import java.util.List;

/** Выдача экземпляра: читатель, свободный экземпляр, зал и срок возврата. */
public class IssueLoanController {

    private final ApiClient api = ApiClient.get();

    @FXML private TextField readerSearchField;
    @FXML private TableView<Reader> readersTable;
    @FXML private TableColumn<Reader, String> colReaderName;
    @FXML private TableColumn<Reader, String> colReaderType;
    @FXML private TableColumn<Reader, String> colReaderPhone;
    @FXML private TableColumn<Reader, String> colReaderLogin;
    @FXML private ComboBox<BookCopy> copyCombo;
    @FXML private ComboBox<Hall> hallCombo;
    @FXML private DatePicker returnDatePicker;
    @FXML private Label feedbackLabel;


    @FXML
    private void initialize() {
        com.dostoevsky.library.util.EmptyStates.apply(readersTable, "Читатели не найдены");
        readersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colReaderName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colReaderType.setCellValueFactory(new PropertyValueFactory<>("readerType"));
        colReaderPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colReaderLogin.setCellValueFactory(new PropertyValueFactory<>("login"));

        try {
            hallCombo.setItems(FXCollections.observableArrayList(api.getAllHalls()));
            if (!hallCombo.getItems().isEmpty()) {
                hallCombo.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            setFeedback("Не удалось загрузить залы: " + e.getMessage(), false);
        }
        // В списке только свободные экземпляры, поэтому статус не дублируем.
        copyCombo.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(BookCopy item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null
                        : item.getInventoryNumber() + " — " + item.getBookTitle());
            }
        });
        copyCombo.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(BookCopy item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null
                        : item.getInventoryNumber() + " — " + item.getBookTitle());
            }
        });
        returnDatePicker.setValue(LocalDate.now().plusDays(14));
        loadReaders(null);
        loadAvailableCopies();
    }

    private void loadReaders(String query) {
        try {
            List<Reader> readers = api.searchReaders(query);
            readersTable.setItems(FXCollections.observableArrayList(readers));
            if (!readers.isEmpty()) {
                readersTable.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            setFeedback("Не удалось загрузить читателей: " + e.getMessage(), false);
        }
    }

    private void loadAvailableCopies() {
        try {
            List<BookCopy> available = api.getAllCopies().stream()
                    .filter(c -> BookCopy.AVAILABLE.equals(c.getStatus()))
                    .toList();
            copyCombo.setItems(FXCollections.observableArrayList(available));
            if (!available.isEmpty()) {
                copyCombo.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            setFeedback("Не удалось загрузить экземпляры: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onSearchReaders() {
        loadReaders(readerSearchField.getText());
    }

    @FXML
    private void onResetReaders() {
        readerSearchField.clear();
        loadReaders(null);
    }

    @FXML
    private void onIssue() {
        Reader reader = readersTable.getSelectionModel().getSelectedItem();
        BookCopy copy = copyCombo.getSelectionModel().getSelectedItem();
        Hall hall = hallCombo.getSelectionModel().getSelectedItem();
        LocalDate planned = returnDatePicker.getValue();

        if (reader == null || copy == null || hall == null) {
            setFeedback("Выберите читателя, экземпляр и зал", false);
            return;
        }
        try {
            api.issueLoan(reader.getReaderId(), copy.getCopyId(),
                    hall.getHallId(), planned);
            NotificationCenter.push(NotificationCenter.Kind.SUCCESS, "Выдача",
                    "«" + copy.getBookTitle() + "» — " + reader.getFullName());
            setFeedback("Выдано: «" + copy.getBookTitle() + "» (" + copy.getInventoryNumber()
                    + ") — " + reader.getFullName(), true);
            loadAvailableCopies();
        } catch (ApiException e) {
            setFeedback("Ошибка выдачи: " + e.getMessage(), false);
        }
    }

    private void setFeedback(String message, boolean success) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-ok", "feedback-error");
        feedbackLabel.getStyleClass().add(success ? "feedback-ok" : "feedback-error");
    }
}
