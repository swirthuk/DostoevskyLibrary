package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Hall;
import com.dostoevsky.library.service.HallService;
import com.dostoevsky.library.service.LibraryException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;
import java.util.List;

/** Залы библиотеки: добавление, переименование и удаление. */
public class HallsController {

    @FXML private TextField newHallField;
    @FXML private TableView<Hall> hallsTable;
    @FXML private TableColumn<Hall, Integer> colId;
    @FXML private TableColumn<Hall, String> colName;
    @FXML private Label countLabel;
    @FXML private Label feedbackLabel;

    private final HallService hallService = new HallService();

    @FXML
    private void initialize() {
        hallsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colId.setCellValueFactory(new PropertyValueFactory<>("hallId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        load();
    }

    private void load() {
        try {
            List<Hall> halls = hallService.getAllHalls();
            hallsTable.setItems(FXCollections.observableArrayList(halls));
            countLabel.setText(halls.size() + " залов");
            if (!halls.isEmpty()) {
                hallsTable.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить залы: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onAdd() {
        try {
            hallService.addHall(newHallField.getText());
            setFeedback("Зал добавлен", true);
            newHallField.clear();
            load();
        } catch (LibraryException e) {
            setFeedback(e.getMessage(), false);
        } catch (SQLException e) {
            setFeedback("Ошибка: " + e.getMessage(), false);
        }
    }

    @FXML
    private void onRename() {
        Hall hall = hallsTable.getSelectionModel().getSelectedItem();
        if (hall == null) {
            setFeedback("Выберите зал в таблице", false);
            return;
        }
        TextInputDialog dialog = new TextInputDialog(hall.getName());
        dialog.setTitle("Переименовать зал");
        dialog.setHeaderText(null);
        dialog.setContentText("Новое название:");
        dialog.showAndWait().ifPresent(name -> {
            try {
                hallService.renameHall(hall.getHallId(), name);
                setFeedback("Зал переименован", true);
                load();
            } catch (LibraryException e) {
                setFeedback(e.getMessage(), false);
            } catch (SQLException e) {
                setFeedback("Ошибка: " + e.getMessage(), false);
            }
        });
    }

    @FXML
    private void onDelete() {
        Hall hall = hallsTable.getSelectionModel().getSelectedItem();
        if (hall == null) {
            setFeedback("Выберите зал в таблице", false);
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить зал «" + hall.getName() + "»?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().filter(ButtonType.YES::equals).isPresent()) {
            try {
                hallService.deleteHall(hall.getHallId());
                setFeedback("Зал удалён", true);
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
