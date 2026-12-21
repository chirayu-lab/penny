package com.penny;

import com.penny.database.Database;
import com.penny.models.Transaction;
import com.penny.services.SettingsService;
import com.penny.services.TransactionService;
import com.penny.views.AddTransactionView;
import com.penny.views.BudgetsView;
import com.penny.views.SettingsView;
import com.penny.views.TransactionsView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

public class Main extends Application {

    private final TransactionService transactionService = new TransactionService();
    private final SettingsService settingsService = new SettingsService();
    private final Map<String, Button> navigationButtons = new LinkedHashMap<>();
    private final XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
    private final XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();

    private BorderPane root;
    private Stage stage;
    private VBox dashboardPage;
    private TransactionsView transactionsView;
    private BudgetsView budgetsView;
    private SettingsView settingsView;
    private ScrollPane dashboardScroll;
    private ScrollPane transactionsScroll;
    private ScrollPane budgetsScroll;
    private ScrollPane settingsScroll;
    private NumberAxis chartYAxis;
    private TableView<Transaction> recentTransactions;
    private Label balanceValue;
    private Label incomeValue;
    private Label expenseValue;
    private Label monthlyIncomeValue;
    private Label monthlyExpenseValue;

    private String formatMoney(double amount) {
        return settingsService.formatCurrency(amount);
    }

    private VBox statCard(String title, Label value, String note) {
        VBox card = new VBox(12);
        card.getStyleClass().add("stat-card");

        Label heading = new Label(title);
        heading.getStyleClass().add("stat-label");
        value.getStyleClass().add("stat-value");

        Label description = new Label(note);
        description.getStyleClass().add("stat-note");
        card.getChildren().addAll(heading, value, description);
        return card;
    }

    private VBox sidebar(Consumer<String> onNavigate) {
        VBox side = new VBox(15);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(220);

        Label logo = new Label("◈ Penny");
        logo.getStyleClass().add("brand");

        Label menu = new Label("MENU");
        menu.getStyleClass().add("sidebar-heading");

        VBox nav = new VBox(8);
        Map<String, String> items = new LinkedHashMap<>();
        items.put("Dashboard", "⌂");
        items.put("Transactions", "↔");
        items.put("Budgets", "▤");
        items.put("Settings", "⚙");
        for (Map.Entry<String, String> entry : items.entrySet()) {
            String item = entry.getKey();
            Button button = new Button(entry.getValue() + "   " + item);
            button.setMaxWidth(Double.MAX_VALUE);
            button.getStyleClass().add("nav-button");
            button.setOnAction(event -> onNavigate.accept(item));
            navigationButtons.put(item, button);
            nav.getChildren().add(button);
        }
        navigationButtons.get("Dashboard").getStyleClass().add("nav-active");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label footer = new Label("Penny v1.0.0");
        footer.getStyleClass().add("sidebar-footer");
        side.getChildren().addAll(logo, menu, nav, spacer, footer);
        return side;
    }

    private VBox chartSection() {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        xAxis.setLabel("Month");
        chartYAxis = yAxis;
        yAxis.setLabel("Amount (" + settingsService.getCurrencySymbol() + ")");

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Income vs Expenses");
        chart.setLegendVisible(true);
        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(280);

        incomeSeries.setName("Income");
        expenseSeries.setName("Expenses");
        chart.getData().addAll(incomeSeries, expenseSeries);

        VBox section = new VBox(15);
        section.getStyleClass().add("section-card");
        Label title = new Label("Financial Overview");
        title.getStyleClass().add("section-title");
        section.getChildren().addAll(title, chart);
        return section;
    }

    private VBox recentTransactionsSection() {
        VBox section = new VBox(15);
        section.getStyleClass().add("section-card");

        Label title = new Label("Recent Transactions");
        title.getStyleClass().add("section-title");

        recentTransactions = new TableView<>();
        addTextColumn(recentTransactions, "Title", Transaction::getTitle, 190);
        addTextColumn(recentTransactions, "Category", Transaction::getCategory, 120);
        addTextColumn(recentTransactions, "Date",
                transaction -> transaction.getDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy")), 110);
        addTextColumn(recentTransactions, "Amount",
                transaction -> formatMoney(transaction.getAmount()), 130);
        addTextColumn(recentTransactions, "Type",
                transaction -> transaction.getType().charAt(0)
                        + transaction.getType().substring(1).toLowerCase(Locale.ROOT), 100);
        recentTransactions.setPlaceholder(new Label("No transactions yet. Add your first one!"));
        recentTransactions.setPrefHeight(280);
        recentTransactions.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        section.getChildren().addAll(title, recentTransactions);
        return section;
    }

    private void addTextColumn(
            TableView<Transaction> table,
            String heading,
            Function<Transaction, String> value,
            double width) {
        TableColumn<Transaction, String> column = new TableColumn<>(heading);
        column.setCellValueFactory(cell ->
                new SimpleStringProperty(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        table.getColumns().add(column);
    }

    private VBox dashboardContent() {
        VBox content = new VBox(22);
        content.setPadding(new Insets(30));

        Label title = new Label("Dashboard");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Your financial overview at a glance.");
        subtitle.getStyleClass().add("subtitle");

        Button add = new Button("+ Add Transaction");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event ->
                new AddTransactionView(settingsService).show(stage, this::refreshData));

        HBox heading = new HBox(title, new Region(), add);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading.getChildren().get(1), Priority.ALWAYS);

        balanceValue = new Label(formatMoney(0));
        incomeValue = new Label(formatMoney(0));
        expenseValue = new Label(formatMoney(0));
        monthlyIncomeValue = new Label(formatMoney(0));
        monthlyExpenseValue = new Label(formatMoney(0));

        HBox totals = new HBox(18,
                statCard("TOTAL BALANCE", balanceValue, "All-time income minus expenses"),
                statCard("TOTAL INCOME", incomeValue, "Income across all transactions"),
                statCard("TOTAL EXPENSES", expenseValue, "Expenses across all transactions"));
        for (var card : totals.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
        }

        HBox currentMonth = new HBox(18,
                statCard("THIS MONTH'S INCOME", monthlyIncomeValue, "Income recorded this month"),
                statCard("THIS MONTH'S EXPENSES", monthlyExpenseValue, "Expenses recorded this month"));
        for (var card : currentMonth.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
        }

        content.getChildren().addAll(heading, subtitle, totals, currentMonth,
                chartSection(), recentTransactionsSection());
        return content;
    }

    private ScrollPane scrollable(VBox content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return pane;
    }

    private void navigate(String page) {
        Button selected = navigationButtons.get(page);
        for (Button button : navigationButtons.values()) {
            button.getStyleClass().remove("nav-active");
        }
        if (selected != null) {
            selected.getStyleClass().add("nav-active");
        }

        switch (page) {
            case "Transactions" -> {
                transactionsView.refreshTransactions();
                root.setCenter(transactionsScroll);
            }
            case "Budgets" -> {
                budgetsView.refreshBudgets();
                root.setCenter(budgetsScroll);
            }
            case "Settings" -> root.setCenter(settingsScroll);
            default -> {
                root.setCenter(dashboardScroll);
                refreshDashboard();
            }
        }
    }

    private void refreshData() {
        refreshDashboard();
        if (transactionsView != null) {
            transactionsView.refreshTransactions();
        }
        if (budgetsView != null) {
            budgetsView.refreshBudgets();
        }
    }

    private void settingsChanged() {
        applyTheme();
        chartYAxis.setLabel("Amount (" + settingsService.getCurrencySymbol() + ")");
        refreshData();
    }

    private void applyTheme() {
        if (root == null) {
            return;
        }
        root.getStyleClass().remove("theme-light");
        if ("LIGHT".equals(settingsService.getTheme())) {
            root.getStyleClass().add("theme-light");
        }
    }

    private void refreshDashboard() {
        try {
            List<Transaction> transactions = transactionService.getAllTransactions();
            double totalIncome = 0;
            double totalExpenses = 0;
            double monthlyIncome = 0;
            double monthlyExpenses = 0;
            YearMonth currentMonth = YearMonth.now();

            for (Transaction transaction : transactions) {
                boolean isIncome = "INCOME".equalsIgnoreCase(transaction.getType());
                double amount = transaction.getAmount();
                if (isIncome) {
                    totalIncome += amount;
                } else {
                    totalExpenses += amount;
                }
                if (YearMonth.from(transaction.getDate()).equals(currentMonth)) {
                    if (isIncome) {
                        monthlyIncome += amount;
                    } else {
                        monthlyExpenses += amount;
                    }
                }
            }

            balanceValue.setText(formatMoney(totalIncome - totalExpenses));
            incomeValue.setText(formatMoney(totalIncome));
            expenseValue.setText(formatMoney(totalExpenses));
            monthlyIncomeValue.setText(formatMoney(monthlyIncome));
            monthlyExpenseValue.setText(formatMoney(monthlyExpenses));
            recentTransactions.getItems().setAll(transactions.stream().limit(8).toList());
            updateChart(transactions);
        } catch (SQLException e) {
            showDatabaseError("Could not load dashboard data", e);
        }
    }

    private void updateChart(List<Transaction> transactions) {
        Map<YearMonth, double[]> monthlyData = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            monthlyData.put(current.minusMonths(i), new double[]{0, 0});
        }
        for (Transaction transaction : transactions) {
            double[] totals = monthlyData.get(YearMonth.from(transaction.getDate()));
            if (totals == null) {
                continue;
            }
            totals["INCOME".equalsIgnoreCase(transaction.getType()) ? 0 : 1] += transaction.getAmount();
        }

        incomeSeries.getData().clear();
        expenseSeries.getData().clear();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
        for (Map.Entry<YearMonth, double[]> entry : monthlyData.entrySet()) {
            String month = entry.getKey().format(formatter);
            incomeSeries.getData().add(new XYChart.Data<>(month, entry.getValue()[0]));
            expenseSeries.getData().add(new XYChart.Data<>(month, entry.getValue()[1]));
        }
    }

    private void showDatabaseError(String header, SQLException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Database Error");
        alert.setHeaderText(header);
        alert.setContentText(exception.getMessage());
        alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles/main.css").toExternalForm());
        if ("LIGHT".equals(settingsService.getTheme())) {
            alert.getDialogPane().getStyleClass().add("theme-light");
        }
        alert.showAndWait();
    }

    @Override
    public void start(Stage stage) {
        Database.initialize();
        try {
            settingsService.load();
        } catch (SQLException exception) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Settings Error");
            alert.setHeaderText("Could not load Penny settings");
            alert.setContentText(exception.getMessage());
            alert.showAndWait();
            Platform.exit();
            return;
        }
        this.stage = stage;

        root = new BorderPane();
        root.setLeft(sidebar(this::navigate));
        transactionsView = new TransactionsView(stage, this::refreshData, settingsService);
        budgetsView = new BudgetsView(stage, settingsService);
        settingsView = new SettingsView(stage, settingsService,
                this::settingsChanged, this::refreshData);
        dashboardPage = dashboardContent();
        dashboardScroll = scrollable(dashboardPage);
        transactionsScroll = scrollable(transactionsView);
        budgetsScroll = scrollable(budgetsView);
        settingsScroll = scrollable(settingsView);
        root.setCenter(dashboardScroll);

        Scene scene = new Scene(root, 1200, 850);
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        applyTheme();
        stage.setTitle("Penny | Personal Finance");
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
        refreshDashboard();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
