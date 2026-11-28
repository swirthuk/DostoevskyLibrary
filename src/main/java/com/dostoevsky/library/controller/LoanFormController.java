package com.dostoevsky.library.controller;

import com.dostoevsky.library.dao.HallDao;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.LibraryException;
import com.dostoevsky.library.service.LoanService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Форма выдачи книги. Подключается к рабочему месту библиотекаря
 * на этапе функциональности выдачи; запись о сотруднике передаётся извне.
 */
public class LoanFormController {

    @FXML private ComboBox<Reader> readerCombo;
    @FXML private ComboBox<BookCopy> copyCombo;
    @FXML private ComboBox<Hall> hallCombo;
    @FXML private DatePicker returnDatePicker;
    @FXML private Label errorLabel;

    private final HallDao hallDao = new HallDao();
    private final CatalogService catalogService = new CatalogService();
    private final LoanService loanService = new LoanService();

    private int currentStaffId = 1;

    @FXML
    private void initialize() {
        try {
            copyCombo.setItems(FXCollections.observableArrayList(
                    catalogService.getAllCopies().stream()
                            .filter(c -> BookCopy.AVAILABLE.equals(c.getStatus()))
                            .toList()));
            List<Hall> halls = hallDao.findAll();
            hallCombo.setItems(FXCollections.observableArrayList(halls));
            hallCombo.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            showError("Не удалось загрузить данные: " + e.getMessage());
        }
        returnDatePicker.setValue(LocalDate.now().plusDays(14));
    }

    /** Читатели и сотрудник подставляются вызывающим экраном. */
    public void prepare(List<Reader> readers, int staffId) {
        this.currentStaffId = staffId;
        readerCombo.setItems(FXCollections.observableArrayList(readers));
        readerCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void onIssue() {
        Reader reader = readerCombo.getSelectionModel().getSelectedItem();
        BookCopy copy = copyCombo.getSelectionModel().getSelectedItem();
        Hall hall = hallCombo.getSelectionModel().getSelectedItem();
        LocalDate returnDate = returnDatePicker.getValue();
        if (reader == null || copy == null || hall == null) {
            showError("Выберите читателя, экземпляр и зал");
            return;
        }
        try {
            loanService.issueLoan(reader.getReaderId(), copy.getCopyId(),
                    currentStaffId, hall.getHallId(), returnDate);
            ((Stage) readerCombo.getScene().getWindow()).close();
        } catch (LibraryException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Ошибка выдачи: " + e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        ((Stage) readerCombo.getScene().getWindow()).close();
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
