package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.LoanService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;
import java.sql.Date;
import java.util.List;

/** История библиотечных операций: все выдачи и возвраты с фильтрами. */
public class LoanHistoryController {

    @FXML private TextField searchField;
    @FXML private CheckBox overdueOnly;
    @FXML private Label countLabel;
    @FXML private TableView<Loan> historyTable;
    @FXML private TableColumn<Loan, String> colBook;
    @FXML private TableColumn<Loan, String> colReader;
    @FXML private TableColumn<Loan, String> colInventory;
    @FXML private TableColumn<Loan, String> colIssued;
    @FXML private TableColumn<Loan, String> colPlanned;
    @FXML private TableColumn<Loan, String> colReturned;
    @FXML private TableColumn<Loan, String> colIssueHall;
    @FXML private TableColumn<Loan, String> colReturnHall;

    private final LoanService loanService = new LoanService();

    @FXML
    private void initialize() {
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        com.dostoevsky.library.util.EmptyStates.apply(historyTable,
                "Операций по выбранным условиям нет");
        colBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colReader.setCellValueFactory(new PropertyValueFactory<>("readerName"));
        colInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colIssued.setCellValueFactory(cell -> text(cell.getValue().getIssueDate()));
        colPlanned.setCellValueFactory(cell -> text(cell.getValue().getPlannedReturnDate()));
        colReturned.setCellValueFactory(cell -> text(cell.getValue().getActualReturnDate()));
        colIssueHall.setCellValueFactory(new PropertyValueFactory<>("issueHallName"));
        colReturnHall.setCellValueFactory(new PropertyValueFactory<>("returnHallName"));

        load(null);
    }

    private SimpleStringProperty text(Date date) {
        return new SimpleStringProperty(date == null ? "—" : date.toString());
    }

    @FXML
    private void onSearch() {
        load(searchField.getText());
    }

    @FXML
    private void onReset() {
        searchField.clear();
        overdueOnly.setSelected(false);
        load(null);
    }

    private void load(String query) {
        try {
            List<Loan> loans = loanService.getHistory();
            if (query != null && !query.isBlank()) {
                String q = query.trim().toLowerCase();
                loans = loans.stream()
                        .filter(l -> contains(l.getReaderName(), q)
                                || contains(l.getBookTitle(), q)
                                || contains(l.getInventoryNumber(), q))
                        .toList();
            }
            if (overdueOnly.isSelected()) {
                loans = loans.stream().filter(Loan::isOverdue).toList();
            }
            historyTable.setItems(FXCollections.observableArrayList(loans));
            countLabel.setText(loans.size() + " записей");
        } catch (SQLException e) {
            countLabel.setText("Ошибка: " + e.getMessage());
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }
}
