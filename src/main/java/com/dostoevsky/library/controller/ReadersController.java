package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.model.Reader;
import com.dostoevsky.library.service.LoanService;
import com.dostoevsky.library.service.ReaderService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

/** Читатели: поиск, регистрация, редактирование и история выдач. */
public class ReadersController {

    @FXML private TextField searchField;
    @FXML private TableView<Reader> readersTable;
    @FXML private TableColumn<Reader, String> colName;
    @FXML private TableColumn<Reader, String> colType;
    @FXML private TableColumn<Reader, String> colPhone;
    @FXML private TableColumn<Reader, String> colEmail;
    @FXML private TableColumn<Reader, String> colTicket;
    @FXML private TableColumn<Reader, String> colLogin;
    @FXML private TableView<Loan> loansTable;
    @FXML private TableColumn<Loan, String> colLoanBook;
    @FXML private TableColumn<Loan, String> colLoanInventory;
    @FXML private TableColumn<Loan, String> colLoanIssued;
    @FXML private TableColumn<Loan, String> colLoanPlanned;
    @FXML private TableColumn<Loan, String> colLoanReturned;
    @FXML private Label countLabel;
    @FXML private Label feedbackLabel;

    private final ReaderService readerService = new ReaderService();
    private final LoanService loanService = new LoanService();

    @FXML
    private void initialize() {
        readersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        com.dostoevsky.library.util.EmptyStates.apply(readersTable, "Читатели не найдены");
        com.dostoevsky.library.util.EmptyStates.apply(loansTable, "У читателя ещё не было выдач");
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colType.setCellValueFactory(new PropertyValueFactory<>("readerType"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colTicket.setCellValueFactory(new PropertyValueFactory<>("studentTicket"));
        colLogin.setCellValueFactory(new PropertyValueFactory<>("login"));

        colLoanBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colLoanInventory.setCellValueFactory(new PropertyValueFactory<>("inventoryNumber"));
        colLoanIssued.setCellValueFactory(cell -> text(cell.getValue().getIssueDate()));
        colLoanPlanned.setCellValueFactory(cell -> text(cell.getValue().getPlannedReturnDate()));
        colLoanReturned.setCellValueFactory(cell -> text(cell.getValue().getActualReturnDate()));

        readersTable.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, reader) -> loadLoans(reader));
        loadReaders();
    }

    private SimpleStringProperty text(Date date) {
        return new SimpleStringProperty(date == null ? "—" : date.toString());
    }

    private void loadReaders() {
        try {
            List<Reader> readers = readerService.search(searchField.getText());
            readersTable.setItems(FXCollections.observableArrayList(readers));
            countLabel.setText(readers.size() + " читателей");
            if (!readers.isEmpty()) {
                readersTable.getSelectionModel().selectFirst();
            } else {
                loansTable.setItems(FXCollections.emptyObservableList());
            }
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить читателей: " + e.getMessage(), false);
        }
    }

    private void loadLoans(Reader reader) {
        if (reader == null) {
            return;
        }
        try {
            List<Loan> loans = loanService.getHistoryByReader(reader.getReaderId());
            loansTable.setItems(FXCollections.observableArrayList(loans));
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить выдачи: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onSearch() {
        loadReaders();
    }

    @FXML
    private void onReset() {
        searchField.clear();
        loadReaders();
    }

    @FXML
    private void onAdd() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        Reader selected = readersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            setFeedback("Выберите читателя в таблице", false);
            return;
        }
        openForm(selected);
    }

    private void openForm(Reader reader) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/reader_form.fxml"));
            Parent root = loader.load();
            ReaderFormController controller = loader.getController();
            controller.setReader(reader);
            Scene scene = new Scene(root);
            com.dostoevsky.library.util.Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(reader == null ? "Регистрация читателя" : "Данные читателя");
            stage.setScene(scene);
            stage.setOnHidden(e -> loadReaders());
            stage.showAndWait();
        } catch (Exception e) {
            setFeedback("Не удалось открыть форму: " + e.getMessage(), false);
        }
    }

    private void setFeedback(String message, boolean success) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-ok", "feedback-error");
        feedbackLabel.getStyleClass().add(success ? "feedback-ok" : "feedback-error");
    }
}
