package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.LoanService;
import com.dostoevsky.library.service.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;
import java.util.List;

/** Личный кабинет читателя: приветствие и текущие выдачи. */
public class ReaderHomeController {

    @FXML private Label greetingLabel;
    @FXML private Label summaryLabel;
    @FXML private TableView<Loan> loansTable;
    @FXML private TableColumn<Loan, String> colBook;
    @FXML private TableColumn<Loan, String> colInventory;
    @FXML private TableColumn<Loan, String> colPlanned;
    @FXML private TableColumn<Loan, String> colStatus;

    private final LoanService loanService = new LoanService();

    @FXML
    private void initialize() {
        com.dostoevsky.library.util.EmptyStates.apply(loansTable, "Сейчас у вас нет выданных книг");
        loansTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colPlanned.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getPlannedReturnDate() == null
                        ? ""
                        : cell.getValue().getPlannedReturnDate().toString()));
        colStatus.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().isOverdue() ? "Просрочено" : "Выдано"));
        colStatus.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setText(empty ? null : value);
                setStyle(empty || value == null ? "" : "-fx-text-fill: " + ("Просрочено".equals(value) ? "#A6402F" : "#1E4D3B") + ";");
            }
        });

        AuthenticatedUser user = Session.current();
        if (user != null) {
            greetingLabel.setText("Здравствуйте, " + user.displayName() + "!");
        }
        loadLoans();
    }

    private void loadLoans() {
        if (!Session.isReader()) {
            return;
        }
        try {
            List<Loan> loans = loanService.getHistoryByReader(Session.current().id()).stream()
                    .filter(Loan::isActive)
                    .toList();
            loansTable.setItems(FXCollections.observableArrayList(loans));
            long overdue = loans.stream().filter(Loan::isOverdue).count();
            summaryLabel.setText(loans.isEmpty()
                    ? "Сейчас у вас нет выданных книг."
                    : "Активных выдач: " + loans.size() + (overdue > 0 ? ", просрочено: " + overdue : ""));
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Не удалось загрузить выдачи: " + e.getMessage(), ButtonType.OK);
            alert.setHeaderText(null);
            alert.showAndWait();
        }
    }
}
