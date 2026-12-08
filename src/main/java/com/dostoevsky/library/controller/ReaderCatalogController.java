package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.CoverService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Каталог для читателя: поиск, фильтры по жанру/языку/доступности, таблица и карточки. */
public class ReaderCatalogController {

    private static final String ALL_GENRES = "Все жанры";
    private static final String ALL_LANGUAGES = "Все языки";

    @FXML private TextField searchField;
    @FXML private ComboBox<String> genreCombo;
    @FXML private ComboBox<String> languageCombo;
    @FXML private CheckBox availableOnly;
    @FXML private ToggleButton tableToggle;
    @FXML private ToggleButton cardsToggle;
    @FXML private Label countLabel;
    @FXML private Label feedbackLabel;
    @FXML private TableView<Book> booksTable;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, String> colAuthor;
    @FXML private TableColumn<Book, Integer> colYear;
    @FXML private TableColumn<Book, String> colGenre;
    @FXML private TableColumn<Book, Integer> colAvailable;
    @FXML private TableColumn<Book, Void> colOpen;
    @FXML private ScrollPane cardsScroll;
    @FXML private FlowPane cardsPane;

    private final CatalogService catalogService = new CatalogService();
    private final CoverService coverService = new CoverService();

    @FXML
    private void initialize() {
        booksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        com.dostoevsky.library.util.EmptyStates.apply(booksTable,
                "Книги не найдены. Измените запрос или фильтры.");
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colAuthor.setCellValueFactory(new PropertyValueFactory<>("authorName"));
        colYear.setCellValueFactory(new PropertyValueFactory<>("year"));
        colGenre.setCellValueFactory(new PropertyValueFactory<>("genre"));
        colAvailable.setCellValueFactory(new PropertyValueFactory<>("availableCopies"));
        addOpenColumn();
        booksTable.setRowFactory(table -> {
            TableRow<Book> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openCard(row.getItem());
                }
            });
            return row;
        });

        loadFilters();
        showTable();
        reload();
        applyPendingSearch();
    }

    /** Запрос из верхней строки поиска оболочки. */
    private void applyPendingSearch() {
        String pending = com.dostoevsky.library.util.SearchBus.take();
        if (pending != null && !pending.isBlank()) {
            searchField.setText(pending);
            reload();
        }
    }

    private void loadFilters() {
        try {
            List<Book> all = catalogService.getAllBooks();
            List<String> genres = all.stream().map(Book::getGenre)
                    .filter(g -> g != null && !g.isBlank()).distinct().sorted().collect(Collectors.toList());
            List<String> languages = all.stream().map(Book::getLanguage)
                    .filter(l -> l != null && !l.isBlank()).distinct().sorted().collect(Collectors.toList());

            genres.add(0, ALL_GENRES);
            languages.add(0, ALL_LANGUAGES);

            genreCombo.setItems(FXCollections.observableArrayList(genres));
            genreCombo.getSelectionModel().selectFirst();
            languageCombo.setItems(FXCollections.observableArrayList(languages));
            languageCombo.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить фильтры: " + e.getMessage());
        }
    }

    private void addOpenColumn() {
        colOpen.setCellFactory(param -> new TableCell<>() {
            private final Button open = new Button("Открыть");
            {
                open.getStyleClass().add("quiet");
                open.setOnAction(e -> openCard(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : open);
            }
        });
    }

    @FXML
    private void onSearch() {
        reload();
    }

    @FXML
    private void onFilter() {
        reload();
    }

    @FXML
    private void onShowTable() {
        showTable();
    }

    @FXML
    private void onShowCards() {
        showCards();
    }

    private void showTable() {
        tableToggle.setSelected(true);
        cardsToggle.setSelected(false);
        booksTable.setVisible(true);
        booksTable.setManaged(true);
        cardsScroll.setVisible(false);
        cardsScroll.setManaged(false);
    }

    private void showCards() {
        cardsToggle.setSelected(true);
        tableToggle.setSelected(false);
        booksTable.setVisible(false);
        booksTable.setManaged(false);
        cardsScroll.setVisible(true);
        cardsScroll.setManaged(true);
    }

    private void reload() {
        try {
            String query = searchField.getText();
            String genre = genreCombo.getValue();
            String language = languageCombo.getValue();

            List<Book> books = catalogService.getAllBooks().stream()
                    .filter(b -> query == null || query.isBlank()
                            || contains(b.getTitle(), query) || contains(b.getAuthorName(), query))
                    .filter(b -> genre == null || ALL_GENRES.equals(genre) || genre.equals(b.getGenre()))
                    .filter(b -> language == null || ALL_LANGUAGES.equals(language)
                            || language.equals(b.getLanguage()))
                    .filter(b -> !availableOnly.isSelected() || b.getAvailableCopies() > 0)
                    .sorted(Comparator.comparing(Book::getTitle))
                    .toList();

            booksTable.setItems(FXCollections.observableArrayList(books));
            countLabel.setText(books.size() + " книг по выбранным условиям");
            buildCards(books);
        } catch (SQLException e) {
            setFeedback("Не удалось загрузить каталог: " + e.getMessage());
        }
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query.trim().toLowerCase());
    }

    private void buildCards(List<Book> books) {
        cardsPane.getChildren().clear();
        for (Book book : books) {
            cardsPane.getChildren().add(bookCard(book));
        }
    }

    private VBox bookCard(Book book) {
        StackPane cover = new StackPane();
        cover.getStyleClass().add("cover");
        javafx.scene.image.Image image = coverService.load(book.getIsbn());
        if (image != null) {
            cover.getChildren().add(
                    com.dostoevsky.library.util.ImageFitting.fill(image, 190, 110));
        } else {
            Label initials = new Label(initials(book.getTitle()));
            initials.getStyleClass().add("cover-initials");
            cover.getChildren().add(initials);
        }

        Label title = new Label(book.getTitle());
        title.getStyleClass().add("card-title");
        title.setWrapText(true);
        title.setMaxHeight(40);
        title.setMinHeight(40);

        Label author = new Label(book.getAuthorName());
        author.getStyleClass().add("card-author");
        author.setWrapText(true);
        author.setMaxHeight(32);
        author.setMinHeight(32);

        Label availability = new Label(book.getAvailableCopies() > 0
                ? "Доступно: " + book.getAvailableCopies()
                : "Нет свободных");
        availability.getStyleClass().add(book.getAvailableCopies() > 0
                ? "chip-available-card" : "chip-unavailable-card");

        Label footer = new Label(book.getYear() + " · " + book.getGenre());
        footer.getStyleClass().add("card-footer");

        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        VBox.setVgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

        VBox text = new VBox(4, title, author, spacer, availability, footer);
        text.setAlignment(Pos.TOP_LEFT);
        text.setPadding(new javafx.geometry.Insets(10, 12, 10, 12));

        VBox card = new VBox(0, cover, text);
        card.getStyleClass().add("book-card");
        card.setPrefHeight(276);
        card.setOnMouseClicked(event -> openCard(book));
        return card;
    }

    /** Заглушка обложки: первые буквы слов названия, без случайных картинок. */
    private String initials(String title) {
        if (title == null || title.isBlank()) {
            return "—";
        }
        StringBuilder sb = new StringBuilder();
        for (String word : title.split("[\\s\\-—:,.]+")) {
            if (!word.isBlank() && Character.isLetter(word.charAt(0))) {
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (sb.length() == 2) {
                    break;
                }
            }
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }

    private void openCard(Book book) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/book_card.fxml"));
            Parent root = loader.load();
            BookCardController controller = loader.getController();
            controller.setBook(book);
            Scene scene = new Scene(root);
            com.dostoevsky.library.util.Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(book.getTitle());
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception e) {
            setFeedback("Не удалось открыть карточку книги: " + e.getMessage());
        }
    }

    private void setFeedback(String message) {
        feedbackLabel.setText(message);
        feedbackLabel.getStyleClass().removeAll("feedback-ok", "feedback-error");
        feedbackLabel.getStyleClass().add("feedback-error");
    }
}
