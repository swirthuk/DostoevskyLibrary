package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.LoanService;
import com.dostoevsky.library.service.StatisticsService;
import com.dostoevsky.library.util.EmptyStates;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.Date;
import java.sql.SQLException;

/** Обзор фонда: сводные показатели и последние операции. */
public class LibrarianDashboardController {

    @FXML private Label totalBooksLabel;
    @FXML private Label totalCopiesLabel;
    @FXML private Label availableCopiesLabel;
    @FXML private Label issuedCopiesLabel;
    @FXML private Label activeLoansLabel;
    @FXML private Label overdueLoansLabel;
    @FXML private Label totalReadersLabel;
    @FXML private Label totalHallsLabel;

    @FXML private TableView<Loan> recentTable;
    @FXML private TableColumn<Loan, String> colRecentBook;
    @FXML private TableColumn<Loan, String> colRecentReader;
    @FXML private TableColumn<Loan, String> colRecentIssued;
    @FXML private TableColumn<Loan, String> colRecentPlanned;
    @FXML private TableColumn<Loan, String> colRecentReturned;

    private final StatisticsService stats = new StatisticsService();
    private final LoanService loanService = new LoanService();

    @FXML
    private void initialize() {
        colRecentBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colRecentReader.setCellValueFactory(new PropertyValueFactory<>("readerName"));
        colRecentIssued.setCellValueFactory(cell -> text(cell.getValue().getIssueDate()));
        colRecentPlanned.setCellValueFactory(cell -> text(cell.getValue().getPlannedReturnDate()));
        colRecentReturned.setCellValueFactory(cell -> text(cell.getValue().getActualReturnDate()));
        EmptyStates.apply(recentTable, "Операций пока нет");
        refresh();
    }

    private SimpleStringProperty text(Date date) {
        return new SimpleStringProperty(date == null ? "—" : date.toString());
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    private void refresh() {
        try {
            totalBooksLabel.setText(String.valueOf(stats.getTotalBooks()));
            totalCopiesLabel.setText(String.valueOf(stats.getTotalCopies()));
            availableCopiesLabel.setText(String.valueOf(stats.getAvailableCopies()));
            issuedCopiesLabel.setText(String.valueOf(stats.getIssuedCopies()));
            activeLoansLabel.setText(String.valueOf(stats.getActiveLoansCount()));
            overdueLoansLabel.setText(String.valueOf(stats.getOverdueLoansCount()));
            totalReadersLabel.setText(String.valueOf(stats.getTotalReaders()));
            totalHallsLabel.setText(String.valueOf(stats.getTotalHalls()));
            recentTable.setItems(FXCollections.observableArrayList(loanService.getRecent(5)));
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Не удалось загрузить статистику: " + e.getMessage(), ButtonType.OK);
            alert.setHeaderText(null);
            alert.showAndWait();
        }
    }
}
