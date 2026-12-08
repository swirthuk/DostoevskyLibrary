package com.dostoevsky.library.controller;

import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.ApiException;

import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.model.Loan;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import java.time.LocalDate;
import java.util.List;

/** Возврат книги: выбор активной выдачи, зал возврата, отметка о повреждении. */
public class ReturnLoanController {

    private final ApiClient api = ApiClient.get();

    @FXML private TextField searchField;
    @FXML private CheckBox overdueOnly;
    @FXML private TableView<Loan> loansTable;
    @FXML private TableColumn<Loan, String> colBook;
    @FXML private TableColumn<Loan, String> colReader;
    @FXML private TableColumn<Loan, String> colInventory;
    @FXML private TableColumn<Loan, String> colPlanned;
    @FXML private TableColumn<Loan, String> colStatus;
    @FXML private ComboBox<Hall> hallCombo;
    @FXML private DatePicker returnDatePicker;
    @FXML private CheckBox damagedCheck;
    @FXML private Label feedbackLabel;


    @FXML
    private void initialize() {
        com.dostoevsky.library.util.EmptyStates.apply(loansTable,
                "Активных выдач нет — все книги в фонде");
        loansTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colReader.setCellValueFactory(new PropertyValueFactory<>("readerName"));
        colInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colPlanned.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPlannedReturnDate() == null
                        ? "" : cell.getValue().getPlannedReturnDate().toString()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().isOverdue() ? "Просрочено" : "Выдано"));
        colStatus.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setText(empty ? null : value);
                setStyle(empty ? "" : "-fx-text-fill: " + ("Просрочено".equals(value) ? "#A6402F" : "#1E4D3B") + ";");
            }
        });

        returnDatePicker.setValue(LocalDate.now());
        try {
            hallCombo.setItems(FXCollections.observableArrayList(api.getAllHalls()));
            if (!hallCombo.getItems().isEmpty()) {
                hallCombo.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            setFeedback("Не удалось загрузить залы: " + e.getMessage(), false);
        }
        loadLoans();
    }

    private void loadLoans() {
        try {
            List<Loan> active = api.getActiveLoans();
            String query = searchField.getText();
            if (query != null && !query.isBlank()) {
                String q = query.trim().toLowerCase();
                active = active.stream()
                        .filter(l -> contains(l.getBookTitle(), q)
                                || contains(l.getReaderName(), q)
                                || contains(l.getInventoryNumber(), q))
                        .toList();
            }
            if (overdueOnly.isSelected()) {
                active = active.stream().filter(Loan::isOverdue).toList();
            }
            loansTable.setItems(FXCollections.observableArrayList(active));
            if (!active.isEmpty()) {
                loansTable.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            setFeedback("Не удалось загрузить выдачи: " + e.getMessage(), false);
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    @FXML
    private void onSearch() {
        loadLoans();
    }

    @FXML
    private void onReset() {
        searchField.clear();
        overdueOnly.setSelected(false);
        loadLoans();
    }

    @FXML
    private void onReturn() {
        Loan loan = loansTable.getSelectionModel().getSelectedItem();
        Hall hall = hallCombo.getSelectionModel().getSelectedItem();
        if (loan == null) {
            setFeedback("Выберите выдачу в таблице", false);
            return;
        }
        if (hall == null) {
            setFeedback("Выберите зал возврата", false);
            return;
        }
        try {
            boolean damaged = damagedCheck.isSelected();
            api.returnLoan(loan.getLoanId(), returnDatePicker.getValue(),
                    hall.getHallId(), damaged);
            NotificationCenter.push(
                    damaged ? NotificationCenter.Kind.WARNING : NotificationCenter.Kind.INFO,
                    damaged ? "Возврат с повреждением" : "Возврат",
                    "«" + loan.getBookTitle() + "» — " + loan.getReaderName());
            String tail = damagedCheck.isSelected() ? " (экземпляр помечен повреждённым)" : "";
            setFeedback("Возврат оформлен: «" + loan.getBookTitle() + "» — "
                    + loan.getReaderName() + tail, true);
            damagedCheck.setSelected(false);
            loadLoans();
        } catch (ApiException e) {
            setFeedback("Ошибка возврата: " + e.getMessage(), false);
        }
    }

    private void setFeedback(String message, boolean success) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-ok", "feedback-error");
        feedbackLabel.getStyleClass().add(success ? "feedback-ok" : "feedback-error");
    }
}
