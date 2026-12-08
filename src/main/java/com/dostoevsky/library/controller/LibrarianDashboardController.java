package com.dostoevsky.library.controller;

import com.dostoevsky.library.model.Book;
import com.dostoevsky.library.model.BookCopy;
import com.dostoevsky.library.model.Loan;
import com.dostoevsky.library.service.CatalogService;
import com.dostoevsky.library.service.CoverService;
import com.dostoevsky.library.service.LoanService;
import com.dostoevsky.library.service.StatisticsService;
import com.dostoevsky.library.util.EmptyStates;
import com.dostoevsky.library.util.Icons;
import com.dostoevsky.library.util.ImageFitting;
import com.dostoevsky.library.util.Styles;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

/** Обзор фонда: показатели, последние операции и популярные книги. */
public class LibrarianDashboardController implements ToolbarAware {

    @FXML private Label totalBooksLabel;
    @FXML private Label totalCopiesLabel;
    @FXML private Label availableCopiesLabel;
    @FXML private Label issuedCopiesLabel;
    @FXML private Label activeLoansLabel;
    @FXML private Label overdueLoansLabel;
    @FXML private Label totalReadersLabel;
    @FXML private Label totalHallsLabel;

    @FXML private StackPane iconBooks;
    @FXML private StackPane iconCopies;
    @FXML private StackPane iconAvailable;
    @FXML private StackPane iconIssued;
    @FXML private StackPane iconActive;
    @FXML private StackPane iconOverdue;
    @FXML private StackPane iconReaders;
    @FXML private StackPane iconHalls;

    @FXML private TableView<Loan> recentTable;
    @FXML private TableColumn<Loan, String> colRecentBook;
    @FXML private TableColumn<Loan, String> colRecentReader;
    @FXML private TableColumn<Loan, String> colRecentIssued;
    @FXML private TableColumn<Loan, String> colRecentPlanned;
    @FXML private TableColumn<Loan, String> colRecentReturned;
    @FXML private TableColumn<Loan, String> colRecentStatus;
    @FXML private HBox popularBox;
    @FXML private Button allBooksButton;

    private final StatisticsService stats = new StatisticsService();
    private final LoanService loanService = new LoanService();
    private final CatalogService catalogService = new CatalogService();
    private final CoverService coverService = new CoverService();

    @FXML
    private void initialize() {
        iconBooks.getChildren().add(Icons.create("catalog", 17, "#6E6A60"));
        iconCopies.getChildren().add(Icons.create("copies", 17, "#6E6A60"));
        iconAvailable.getChildren().add(Icons.create("check", 17, "#1E4D3B"));
        iconIssued.getChildren().add(Icons.create("issue", 17, "#9A6318"));
        iconActive.getChildren().add(Icons.create("history", 17, "#4A463E"));
        iconOverdue.getChildren().add(Icons.create("alert", 17, "#A6402F"));
        iconReaders.getChildren().add(Icons.create("readers", 17, "#6E6A60"));
        iconHalls.getChildren().add(Icons.create("halls", 17, "#6E6A60"));

        allBooksButton.setGraphic(Icons.create("chevron", 14, "#4A463E"));

        recentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        EmptyStates.apply(recentTable, "Операций пока нет");
        colRecentBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colRecentReader.setCellValueFactory(new PropertyValueFactory<>("readerName"));
        colRecentIssued.setCellValueFactory(cell -> text(cell.getValue().getIssueDate()));
        colRecentPlanned.setCellValueFactory(cell -> text(cell.getValue().getPlannedReturnDate()));
        colRecentReturned.setCellValueFactory(cell -> text(cell.getValue().getActualReturnDate()));
        colRecentStatus.setCellValueFactory(cell -> new SimpleStringProperty(statusOf(cell.getValue())));
        colRecentStatus.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setGraphic(null);
                    return;
                }
                Label chip = new Label(value);
                chip.getStyleClass().addAll("chip", chipClass(value));
                setGraphic(chip);
                setText(null);
            }
        });

        refresh();
    }

    @Override
    public Node toolbar() {
        Button refresh = new Button("Обновить");
        refresh.setGraphic(Icons.create("refresh", 15, "#3B372F"));
        refresh.setOnAction(e -> refresh());

        Button add = new Button("Добавить книгу");
        add.getStyleClass().add("primary");
        add.setGraphic(Icons.create("plus", 15, "#FFFFFF"));
        add.setOnAction(e -> openBookForm());

        HBox box = new HBox(10, refresh, add);
        box.setAlignment(Pos.CENTER_RIGHT);
        return box;
    }

    private SimpleStringProperty text(Date date) {
        return new SimpleStringProperty(date == null ? "—" : date.toString());
    }

    private String statusOf(Loan loan) {
        if (loan.isActive()) {
            return loan.isOverdue() ? "Просрочено" : "Выдано";
        }
        return "Возвращена";
    }

    private String chipClass(String status) {
        return switch (status) {
            case "Просрочено" -> "chip-overdue";
            case "Выдано" -> "chip-issued";
            default -> "chip-returned";
        };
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
            buildPopular();
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Не удалось загрузить статистику: " + e.getMessage(), ButtonType.OK);
            alert.setHeaderText(null);
            alert.showAndWait();
        }
    }

    private void buildPopular() throws SQLException {
        List<Book> books = catalogService.getAllBooks().stream()
                .filter(b -> b.getAvailableCopies() > 0)
                .limit(5)
                .toList();
        popularBox.getChildren().clear();
        for (Book book : books) {
            popularBox.getChildren().add(popularCard(book));
        }
    }

    private VBox popularCard(Book book) {
        StackPane cover = new StackPane();
        cover.getStyleClass().add("popular-cover");
        javafx.scene.image.Image image = coverService.load(book.getIsbn());
        if (image != null) {
            cover.getChildren().add(ImageFitting.fill(image, 160, 200));
        } else {
            Label initials = new Label(initials(book.getTitle()));
            initials.getStyleClass().add("cover-initials");
            cover.getChildren().add(initials);
        }

        Label title = new Label(book.getTitle());
        title.getStyleClass().add("popular-title");
        title.setWrapText(true);
        title.setMaxHeight(38);

        Label author = new Label(book.getAuthorName());
        author.getStyleClass().add("popular-author");

        Label availability = new Label(book.getAvailableCopies() > 0
                ? "Доступно: " + book.getAvailableCopies()
                : "Нет свободных");
        availability.getStyleClass().add(book.getAvailableCopies() > 0
                ? "chip-available-card" : "chip-unavailable-card");

        Label footer = new Label(book.getYear() + " · " + book.getGenre());
        footer.getStyleClass().add("popular-footer");

        VBox card = new VBox(6, cover, title, author, availability, footer);
        card.getStyleClass().add("popular-card");
        card.setAlignment(Pos.TOP_LEFT);
        card.setOnMouseClicked(e -> openBookCard(book));
        return card;
    }

    private void openBookCard(Book book) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/book_card.fxml"));
            Parent root = loader.load();
            ((BookCardController) loader.getController()).setBook(book);
            Scene scene = new Scene(root);
            Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(book.getTitle());
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Не удалось открыть карточку: " + e.getMessage(),
                    ButtonType.OK).showAndWait();
        }
    }

    private void openBookForm() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/book_form.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root);
            Styles.apply(scene);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Новая книга");
            stage.setScene(scene);
            stage.setOnHidden(e -> refresh());
            stage.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Не удалось открыть форму: " + e.getMessage(),
                    ButtonType.OK).showAndWait();
        }
    }

    @FXML
    private void onAllBooks() {
        ShellNav.go("catalog");
    }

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
}
