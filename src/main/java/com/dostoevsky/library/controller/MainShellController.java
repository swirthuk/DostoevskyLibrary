package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;
import com.dostoevsky.library.service.Session;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Каркас приложения: постоянная боковая навигация и рабочая область.
 * Набор разделов зависит от роли вошедшего пользователя.
 */
public class MainShellController {

    /** Раздел меню: ключ, подпись, заголовок области и FXML-содержимое. */
    private record Section(String key, String menuTitle, String title, String subtitle, String fxml) {
    }

    @FXML private VBox navBox;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Label sectionTitleLabel;
    @FXML private Label sectionSubtitleLabel;
    @FXML private StackPane contentPane;

    private final List<Button> navButtons = new ArrayList<>();
    private List<Section> sections;

    @FXML
    private void initialize() {
        AuthenticatedUser user = Session.current();
        if (user == null) {
            userNameLabel.setText("Гость");
            userRoleLabel.setText("Требуется вход");
        } else {
            userNameLabel.setText(user.displayName());
            userRoleLabel.setText(user.role() == Role.LIBRARIAN ? "Библиотекарь" : "Читатель");
        }

        sections = buildSections(user == null ? Role.READER : user.role());
        for (Section section : sections) {
            Button item = new Button(section.menuTitle());
            item.getStyleClass().add("nav-item");
            item.setMaxWidth(Double.MAX_VALUE);
            item.setOnAction(e -> open(section, item));
            navButtons.add(item);
            navBox.getChildren().add(item);
        }
        if (!sections.isEmpty()) {
            open(sections.get(0), navButtons.get(0));
        }
    }

    private List<Section> buildSections(Role role) {
        if (role == Role.LIBRARIAN) {
            return List.of(
                    new Section("overview", "Обзор", "Обзор фонда",
                            "Сводные показатели библиотеки", "/fxml/librarian_dashboard.fxml"),
                    new Section("catalog", "Каталог", "Каталог книг",
                            "Поиск, добавление и редактирование книг", "/fxml/book_catalog.fxml"),
                    new Section("issue", "Выдача", "Выдача книги",
                            "Выберите читателя, свободный экземпляр и срок возврата", "/fxml/issue_loan.fxml"),
                    new Section("return", "Возврат", "Возврат книги",
                            "Активные выдачи и оформление возврата", "/fxml/return_loan.fxml"),
                    new Section("history", "История", "История операций",
                            "Все выдачи и возвраты с фильтрами", "/fxml/loan_history.fxml"),
                    new Section("copies", "Экземпляры", "Экземпляры фонда",
                            "Инвентарные номера, статусы и добавление копий", "/fxml/copies.fxml"),
                    new Section("readers", "Читатели", "Читатели",
                            "Регистрация, редактирование и история выдач", "/fxml/readers.fxml"),
                    new Section("halls", "Залы", "Залы библиотеки",
                            "Места выдачи и возврата книг", "/fxml/halls.fxml"));
        }
        return List.of(
                new Section("home", "Главная", "Личный кабинет",
                        "Ваши текущие выдачи и сроки возврата", "/fxml/reader_home.fxml"),
                new Section("catalog", "Каталог", "Каталог книг",
                        "Поиск, фильтры и карточка книги", "/fxml/reader_catalog.fxml"));
    }

    private void open(Section section, Button item) {
        try {
            Node view = new FXMLLoader(getClass().getResource(section.fxml())).load();
            contentPane.getChildren().setAll(view);
            sectionTitleLabel.setText(section.title());
            sectionSubtitleLabel.setText(section.subtitle());

            navButtons.forEach(b -> b.getStyleClass().remove("active"));
            if (!item.getStyleClass().contains("active")) {
                item.getStyleClass().add("active");
            }
        } catch (Exception e) {
            sectionTitleLabel.setText("Ошибка");
            sectionSubtitleLabel.setText(e.getMessage());
            contentPane.getChildren().setAll(new Label("Не удалось открыть раздел: " + e.getMessage()));
        }
    }

    @FXML
    private void onLogout() {
        Session.logout();
        Navigation.openLogin();
        ((Stage) userNameLabel.getScene().getWindow()).close();
    }
}
