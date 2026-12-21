package com.penny.views;

import com.penny.models.Transaction;
import com.penny.services.SettingsService;
import com.penny.services.TransactionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TransactionsView extends VBox {

    private static final String ALL_TYPES = "All types";
    private static final String ALL_CATEGORIES = "All categories";
    private static final String NEWEST = "Newest first";
    private static final String OLDEST = "Oldest first";
    private static final String HIGHEST = "Highest amount";
    private static final String LOWEST = "Lowest amount";
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private final Stage owner;
    private final Runnable onDataChanged;
    private final SettingsService settings;
    private final TransactionService service = new TransactionService();
    private final TextField search = new TextField();
    private final ComboBox<String> typeFilter = new ComboBox<>();
    private final ComboBox<String> categoryFilter = new ComboBox<>();
    private final ComboBox<String> sortFilter = new ComboBox<>();
    private final DatePicker fromDate = new DatePicker();
    private final DatePicker toDate = new DatePicker();
    private final TableView<Transaction> table = new TableView<>();
    private List<Transaction> transactions = new ArrayList<>();
    private boolean loading;

    public TransactionsView(Stage owner, Runnable onDataChanged, SettingsService settings) {
        this.owner = owner;
        this.onDataChanged = onDataChanged;
        this.settings = settings;
        setSpacing(22);
        setPadding(new Insets(30));

        Label title = new Label("Transactions");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Search, filter, edit, and manage your transactions.");
        subtitle.getStyleClass().add("subtitle");

        Button add = new Button("+ Add Transaction");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> new AddTransactionView(settings).show(owner, onDataChanged));
        HBox heading = new HBox(title, new Region(), add);
        heading.setSpacing(10);
        HBox.setHgrow(heading.getChildren().get(1), Priority.ALWAYS);

        search.setPromptText("Search title or description");
        search.setPrefWidth(300);
        typeFilter.getItems().setAll(ALL_TYPES, "INCOME", "EXPENSE");
        typeFilter.setValue(ALL_TYPES);
        categoryFilter.getItems().add(ALL_CATEGORIES);
        categoryFilter.setValue(ALL_CATEGORIES);
        sortFilter.getItems().setAll(NEWEST, OLDEST, HIGHEST, LOWEST);
        sortFilter.setValue(NEWEST);
        fromDate.setPromptText("From date");
        toDate.setPromptText("To date");

        FlowPane firstFilters = new FlowPane(12, 12, search, typeFilter, categoryFilter);
        FlowPane secondFilters = new FlowPane(12, 12,
                labeledControl("From", fromDate),
                labeledControl("To", toDate),
                labeledControl("Sort by", sortFilter));
        VBox filters = new VBox(12, firstFilters, secondFilters);
        filters.getStyleClass().add("section-card");

        buildTable();
        VBox tableSection = new VBox(12, table);
        tableSection.getStyleClass().add("section-card");
        VBox.setVgrow(tableSection, Priority.ALWAYS);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        getChildren().addAll(heading, subtitle, filters, tableSection);
        search.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        typeFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        categoryFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        sortFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        fromDate.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        toDate.valueProperty().addListener((observable, oldValue, newValue) -> applyFilters());
        refreshTransactions();
    }

    private VBox labeledControl(String labelText, javafx.scene.control.Control control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("filter-label");
        VBox field = new VBox(5, label, control);
        return field;
    }

    private void buildTable() {
        table.getColumns().add(column("Title", transaction -> transaction.getTitle(), 180));
        table.getColumns().add(column("Category", transaction -> transaction.getCategory(), 120));
        table.getColumns().add(column("Date",
                transaction -> transaction.getDate().format(DATE_FORMAT), 120));
        table.getColumns().add(column("Amount",
                transaction -> settings.formatCurrency(transaction.getAmount()), 130));
        table.getColumns().add(column("Type", transaction -> titleCase(transaction.getType()), 100));
        table.getColumns().add(actionColumn("Edit", "table-action", transaction ->
                new AddTransactionView(settings).show(owner, transaction, onDataChanged)));
        table.getColumns().add(actionColumn("Delete", "table-action-danger", this::confirmDelete));
        table.setPlaceholder(new Label("No transactions yet. Add your first transaction to get started."));
    }

    private TableColumn<Transaction, String> column(
            String heading, java.util.function.Function<Transaction, String> value, double width) {
        TableColumn<Transaction, String> column = new TableColumn<>(heading);
        column.setCellValueFactory(cell ->
                new SimpleStringProperty(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private TableColumn<Transaction, Void> actionColumn(
            String text, String styleClass, java.util.function.Consumer<Transaction> action) {
        TableColumn<Transaction, Void> column = new TableColumn<>("");
        column.setPrefWidth(82);
        column.setMinWidth(72);
        column.setSortable(false);
        column.setCellFactory(ignored -> new javafx.scene.control.TableCell<>() {
            private final Button button = new Button(text);

            {
                button.getStyleClass().add(styleClass);
                button.setOnAction(event -> {
                    Transaction transaction = getTableView().getItems().get(getIndex());
                    action.accept(transaction);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : button);
            }
        });
        return column;
    }

    private void confirmDelete(Transaction transaction) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(owner);
        confirmation.setTitle("Delete transaction");
        confirmation.setHeaderText("Delete \"" + transaction.getTitle() + "\"?");
        confirmation.setContentText("This transaction will be permanently removed.");
        ButtonType delete = new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);
        confirmation.getButtonTypes().setAll(delete, ButtonType.CANCEL);
        styleDialog(confirmation);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != delete) {
            return;
        }

        try {
            service.deleteTransaction(transaction.getId());
            onDataChanged.run();
        } catch (SQLException exception) {
            showDatabaseError("Could not delete transaction", exception);
        }
    }

    public void refreshTransactions() {
        String previousCategory = categoryFilter.getValue();
        try {
            transactions = service.getAllTransactions();
            loading = true;
            List<String> categories = transactions.stream()
                    .map(Transaction::getCategory)
                    .distinct()
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
            categoryFilter.getItems().setAll(ALL_CATEGORIES);
            categoryFilter.getItems().addAll(categories);
            categoryFilter.setValue(categoryFilter.getItems().contains(previousCategory)
                    ? previousCategory : ALL_CATEGORIES);
            loading = false;
            applyFilters();
        } catch (SQLException exception) {
            loading = false;
            showDatabaseError("Could not load transactions", exception);
        }
    }

    private void applyFilters() {
        if (loading) {
            return;
        }
        String query = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        String selectedType = typeFilter.getValue();
        String selectedCategory = categoryFilter.getValue();
        var start = fromDate.getValue();
        var end = toDate.getValue();

        List<Transaction> filtered = transactions.stream()
                .filter(transaction -> query.isEmpty()
                        || transaction.getTitle().toLowerCase(Locale.ROOT).contains(query)
                        || (transaction.getDescription() != null
                        && transaction.getDescription().toLowerCase(Locale.ROOT).contains(query)))
                .filter(transaction -> ALL_TYPES.equals(selectedType)
                        || transaction.getType().equalsIgnoreCase(selectedType))
                .filter(transaction -> ALL_CATEGORIES.equals(selectedCategory)
                        || transaction.getCategory().equals(selectedCategory))
                .filter(transaction -> start == null || !transaction.getDate().isBefore(start))
                .filter(transaction -> end == null || !transaction.getDate().isAfter(end))
                .sorted(sortComparator(sortFilter.getValue()))
                .toList();

        if (transactions.isEmpty()) {
            table.setPlaceholder(new Label("No transactions yet. Add your first transaction to get started."));
        } else if (filtered.isEmpty()) {
            table.setPlaceholder(new Label("No transactions match these filters. Try changing your search or filters."));
        }
        table.getItems().setAll(filtered);
    }

    private Comparator<Transaction> sortComparator(String selectedSort) {
        Comparator<Transaction> byDate = Comparator.comparing(Transaction::getDate)
                .thenComparingInt(Transaction::getId);
        if (OLDEST.equals(selectedSort)) {
            return byDate;
        }
        if (HIGHEST.equals(selectedSort)) {
            return Comparator.comparingDouble(Transaction::getAmount).reversed()
                    .thenComparing(byDate.reversed());
        }
        if (LOWEST.equals(selectedSort)) {
            return Comparator.comparingDouble(Transaction::getAmount)
                    .thenComparing(byDate.reversed());
        }
        return byDate.reversed();
    }

    private String titleCase(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return value.charAt(0) + value.substring(1).toLowerCase(Locale.ROOT);
    }

    private void showDatabaseError(String header, SQLException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("Database Error");
        alert.setHeaderText(header);
        alert.setContentText(exception.getMessage());
        styleDialog(alert);
        alert.showAndWait();
    }

    private void styleDialog(Alert alert) {
        alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles/main.css").toExternalForm());
        if ("LIGHT".equals(settings.getTheme())) {
            alert.getDialogPane().getStyleClass().add("theme-light");
        }
    }
}
