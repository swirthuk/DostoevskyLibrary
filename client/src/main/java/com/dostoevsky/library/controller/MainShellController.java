package com.dostoevsky.library.controller;

import com.dostoevsky.library.api.ApiClient;
import com.dostoevsky.library.api.TokenStore;
import com.dostoevsky.library.session.Session;
import com.dostoevsky.library.util.NotificationCenter;

import com.dostoevsky.library.model.AuthenticatedUser;
import com.dostoevsky.library.model.Role;
import com.dostoevsky.library.util.Icons;
import com.dostoevsky.library.util.SearchBus;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Popup;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Каркас приложения: боковая навигация, верхняя строка и рабочая область. */
public class MainShellController {

    private final ApiClient api = ApiClient.get();

    private record Section(String key, String menuTitle, String icon,
                           String title, String subtitle, String fxml) {
    }

    private static final String INK = "#2B2822";
    private static final String WHITE = "#FFFFFF";

    @FXML private VBox navBox;
    @FXML private ScrollPane navScroll;
    @FXML private Label sectionTitleLabel;
    @FXML private Label sectionSubtitleLabel;
    @FXML private Label dateLabel;
    @FXML private TextField globalSearchField;
    @FXML private HBox actionsBox;
    @FXML private Button bellButton;
    @FXML private Label badgeLabel;
    @FXML private Button profileButton;
    @FXML private StackPane contentPane;

    private final Map<Button, SVGPath> navIcons = new LinkedHashMap<>();
    private final List<Section> sections = new ArrayList<>();
    private final TokenStore tokenStore = new TokenStore();
    private final DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private void initialize() {
        dateLabel.setText(formatDate(LocalDate.now()));
        bellButton.setGraphic(Icons.create("bell", 18, "#4A463E"));
        profileButton.setGraphic(Icons.create("user", 18, "#4A463E"));
        badgeLabel.setMouseTransparent(true);

        AuthenticatedUser user = Session.current();
        sections.addAll(buildSections(user == null ? Role.READER : user.role()));
        for (Section section : sections) {
            navBox.getChildren().add(navButton(section));
        }

        NotificationCenter.addListener(this::onNotificationsChanged);
        updateBadge();

        ShellNav.register(this::openByKey);
        if (!sections.isEmpty()) {
            open(sections.get(0));
        }
    }

    private List<Section> buildSections(Role role) {
        if (role == Role.LIBRARIAN) {
            return List.of(
                    new Section("overview", "Обзор", "home", "Обзор фонда",
                            "Сводные показатели библиотеки", "/fxml/librarian_dashboard.fxml"),
                    new Section("catalog", "Каталог", "catalog", "Каталог книг",
                            "Поиск, добавление и редактирование книг", "/fxml/book_catalog.fxml"),
                    new Section("issue", "Выдача", "issue", "Выдача книги",
                            "Выберите читателя, свободный экземпляр и срок возврата", "/fxml/issue_loan.fxml"),
                    new Section("return", "Возврат", "return", "Возврат книги",
                            "Активные выдачи и оформление возврата", "/fxml/return_loan.fxml"),
                    new Section("history", "История", "history", "История операций",
                            "Все выдачи и возвраты с фильтрами", "/fxml/loan_history.fxml"),
                    new Section("copies", "Экземпляры", "copies", "Экземпляры фонда",
                            "Инвентарные номера, статусы и добавление копий", "/fxml/copies.fxml"),
                    new Section("readers", "Читатели", "readers", "Читатели",
                            "Регистрация, редактирование и история выдач", "/fxml/readers.fxml"),
                    new Section("halls", "Залы", "halls", "Залы библиотеки",
                            "Места выдачи и возврата книг", "/fxml/halls.fxml"));
        }
        return List.of(
                new Section("home", "Главная", "home", "Личный кабинет",
                        "Ваши текущие выдачи и сроки возврата", "/fxml/reader_home.fxml"),
                new Section("catalog", "Каталог", "catalog", "Каталог книг",
                        "Поиск, фильтры и карточка книги", "/fxml/reader_catalog.fxml"));
    }

    private Button navButton(Section section) {
        SVGPath icon = Icons.create(section.icon(), 18, INK);
        Button button = new Button(section.menuTitle());
        button.getStyleClass().add("nav-item");
        button.setGraphic(icon);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setGraphicTextGap(12);
        button.setOnAction(e -> open(section));
        navIcons.put(button, icon);
        return button;
    }

    private void openByKey(String key) {
        sections.stream()
                .filter(s -> s.key().equals(key))
                .findFirst()
                .ifPresent(this::open);
    }

    private void open(Section section) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(section.fxml()));
            Node view = loader.load();
            contentPane.getChildren().setAll(view);
            sectionTitleLabel.setText(section.title());
            sectionSubtitleLabel.setText(section.subtitle() + " • " + formatDate(LocalDate.now()));

            Object controller = loader.getController();
            actionsBox.getChildren().clear();
            if (controller instanceof ToolbarAware aware && aware.toolbar() != null) {
                actionsBox.getChildren().add(aware.toolbar());
            }

            navIcons.forEach((button, icon) -> {
                button.getStyleClass().remove("active");
                icon.setStroke(javafx.scene.paint.Color.web(INK));
            });
            navIcons.entrySet().stream()
                    .filter(e -> e.getKey().getText().equals(section.menuTitle()))
                    .findFirst()
                    .ifPresent(e -> {
                        e.getKey().getStyleClass().add("active");
                        e.getValue().setStroke(javafx.scene.paint.Color.web(WHITE));
                    });
        } catch (Exception e) {
            sectionTitleLabel.setText("Ошибка");
            sectionSubtitleLabel.setText(e.getMessage());
            contentPane.getChildren().setAll(new Label("Не удалось открыть раздел: " + e.getMessage()));
        }
    }

    /* ===================== Уведомления ===================== */

    private void onNotificationsChanged() {
        if (Platform.isFxApplicationThread()) {
            updateBadge();
        } else {
            Platform.runLater(this::updateBadge);
        }
    }

    private void updateBadge() {
        int unread = NotificationCenter.unreadCount();
        boolean show = unread > 0;
        badgeLabel.setText(show ? (unread > 9 ? "9+" : String.valueOf(unread)) : "");
        badgeLabel.setVisible(show);
        badgeLabel.setManaged(show);
    }

    @FXML
    private void onBell() {
        NotificationCenter.markAllRead();

        VBox panel = new VBox(0);
        panel.getStyleClass().add("popup-panel");
        panel.setPrefWidth(380);
        panel.setMaxHeight(460);

        Label title = new Label("Уведомления");
        title.getStyleClass().add("popup-title");
        HBox header = new HBox(title);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("popup-header");
        panel.getChildren().add(header);

        List<NotificationCenter.Notice> notices = NotificationCenter.all();
        if (notices.isEmpty()) {
            Label empty = new Label("Пока нет событий.\nЗдесь появятся выдачи, возвраты и другие изменения.");
            empty.getStyleClass().add("popup-empty");
            empty.setWrapText(true);
            empty.setPadding(new javafx.geometry.Insets(22, 20, 26, 20));
            panel.getChildren().add(empty);
        } else {
            VBox list = new VBox(0);
            for (NotificationCenter.Notice notice : notices) {
                list.getChildren().add(noticeRow(notice));
            }
            ScrollPane scroll = new ScrollPane(list);
            scroll.setFitToWidth(true);
            scroll.setPrefHeight(Math.min(400, notices.size() * 62 + 8));
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.getStyleClass().add("popup-scroll");
            panel.getChildren().add(scroll);
        }

        showPopup(panel, bellButton);
    }

    private Node noticeRow(NotificationCenter.Notice notice) {
        Label title = new Label(notice.title());
        title.getStyleClass().add("notice-title");

        String time = LocalDateTime.ofInstant(notice.at(), ZoneId.systemDefault()).format(timeFormat);
        Label timeLabel = new Label(time);
        timeLabel.getStyleClass().add("notice-time");

        HBox top = new HBox(8, title, new Region(), timeLabel);
        HBox.setHgrow(top.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        top.setAlignment(Pos.CENTER_LEFT);

        Label text = new Label(notice.text());
        text.getStyleClass().add("notice-text");
        text.setWrapText(true);

        VBox row = new VBox(3, top, text);
        row.getStyleClass().addAll("notice-item", switch (notice.kind()) {
            case SUCCESS -> "notice-success";
            case WARNING -> "notice-warning";
            default -> "notice-info";
        });
        return row;
    }

    /* ===================== Профиль ===================== */

    @FXML
    private void onProfile() {
        AuthenticatedUser user = Session.current();

        VBox panel = new VBox(12);
        panel.getStyleClass().add("popup-panel");
        panel.setPrefWidth(300);

        StackPane avatar = new StackPane();
        avatar.getStyleClass().add("avatar");
        avatar.setMinSize(40, 40);
        avatar.setMaxSize(40, 40);
        Label initials = new Label(user == null ? "?" : initials(user.displayName()));
        initials.getStyleClass().add("avatar-text");
        avatar.getChildren().add(initials);

        Label name = new Label(user == null ? "Гость" : user.displayName());
        name.getStyleClass().add("user-name");
        Label role = new Label(user == null ? "Нет входа"
                : user.role() == Role.LIBRARIAN ? "Библиотекарь" : "Читатель");
        role.getStyleClass().add("user-role");

        VBox info = new VBox(2, name, role);
        HBox header = new HBox(12, avatar, info);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("popup-header");

        Button logout = new Button("Выйти из аккаунта");
        logout.setGraphic(Icons.create("logout", 16, "#3B372F"));
        logout.getStyleClass().add("logout-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> {
            hideOpenPopup();
            onLogout();
        });

        panel.getChildren().addAll(header, logout);
        showPopup(panel, profileButton);
    }

    /* ===================== Служебное ===================== */

    private Popup openPopup;

    private void showPopup(Node content, Node anchor) {
        hideOpenPopup();
        if (content instanceof javafx.scene.Parent parent) {
            var css = getClass().getResource("/css/app.css");
            if (css != null) {
                parent.getStylesheets().add(css.toExternalForm());
            }
        }
        double width = content instanceof Region region && region.getPrefWidth() > 0
                ? region.getPrefWidth() : 320;
        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());

        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.getContent().add(content);
        popup.show(anchor, bounds.getMaxX() - width, bounds.getMaxY() + 8);
        openPopup = popup;
    }

    private void hideOpenPopup() {
        if (openPopup != null) {
            openPopup.hide();
            openPopup = null;
        }
    }

    @FXML
    private void onGlobalSearch() {
        String query = globalSearchField.getText();
        if (query == null || query.isBlank()) {
            return;
        }
        SearchBus.put(query.trim());
        openByKey("catalog");
    }

    @FXML
    private void onLogout() {
        api.logout();
        Session.logout();
        tokenStore.clear();
        Navigation.openLogin();
        ((Stage) sectionTitleLabel.getScene().getWindow()).close();
    }

    private String formatDate(LocalDate date) {
        Locale ru = Locale.forLanguageTag("ru");
        String text = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ru));
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private String initials(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return "?";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : displayName.trim().split("\\s+")) {
            if (!part.isBlank() && Character.isLetter(part.charAt(0))) {
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (sb.length() == 2) {
                    break;
                }
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }
}
