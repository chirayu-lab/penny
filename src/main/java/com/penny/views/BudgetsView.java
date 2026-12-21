package com.penny.views;

import com.penny.models.Budget;
import com.penny.services.BudgetService;
import com.penny.services.SettingsService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BudgetsView extends VBox {

    private static final DateTimeFormatter MONTH_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final Stage owner;
    private final BudgetService service = new BudgetService();
    private final SettingsService settings;
    private final DatePicker monthPicker = new DatePicker(LocalDate.now());
    private final VBox budgetRows = new VBox(14);
    private final Label emptyState = new Label();

    public BudgetsView(Stage owner, SettingsService settings) {
        this.owner = owner;
        this.settings = settings;
        setSpacing(22);
        setPadding(new Insets(30));

        Label title = new Label("Budgets");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Plan monthly category limits and keep an eye on spending.");
        subtitle.getStyleClass().add("subtitle");

        Button add = new Button("+ Add Budget");
        add.getStyleClass().add("primary-button");
        add.setOnAction(event -> showBudgetDialog(null, null));

        HBox heading = new HBox(title, new Region(), add);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading.getChildren().get(1), Priority.ALWAYS);

        monthPicker.setPromptText("Choose month");
        monthPicker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : YearMonth.from(date).format(MONTH_FORMAT);
            }

            @Override
            public LocalDate fromString(String text) {
                return text == null || text.isBlank()
                        ? null : YearMonth.parse(text, MONTH_FORMAT).atDay(1);
            }
        });
        Label monthCaption = new Label("View budgets for");
        monthCaption.getStyleClass().add("filter-label");
        HBox monthControls = new HBox(12, monthCaption, monthPicker);
        monthControls.setAlignment(Pos.CENTER_LEFT);

        emptyState.getStyleClass().add("empty-state");
        budgetRows.setFillWidth(true);
        getChildren().addAll(heading, subtitle, monthControls, emptyState, budgetRows);
        monthPicker.valueProperty().addListener((observable, oldValue, newValue) -> refreshBudgets());
        refreshBudgets();
    }

    public void refreshBudgets() {
        YearMonth month = selectedMonth();
        try {
            List<Budget> budgets = service.getBudgets(month);
            Map<String, Double> expenseTotals = service.getExpenseTotals(month);

            Map<String, Budget> budgetsByCategory = new LinkedHashMap<>();
            for (Budget budget : budgets) {
                budgetsByCategory.put(normalize(budget.getCategory()), budget);
            }
            Map<String, Double> expensesByCategory = new LinkedHashMap<>();
            Map<String, String> displayNames = new LinkedHashMap<>();
            for (Map.Entry<String, Double> entry : expenseTotals.entrySet()) {
                String key = normalize(entry.getKey());
                expensesByCategory.merge(key, entry.getValue(), Double::sum);
                displayNames.putIfAbsent(key, entry.getKey());
            }
            for (Budget budget : budgets) {
                displayNames.put(normalize(budget.getCategory()), budget.getCategory());
            }

            budgetRows.getChildren().clear();
            for (Map.Entry<String, String> entry : displayNames.entrySet()) {
                String key = entry.getKey();
                Budget budget = budgetsByCategory.get(key);
                double spent = expensesByCategory.getOrDefault(key, 0.0);
                budgetRows.getChildren().add(budget == null
                        ? unbudgetedCard(entry.getValue(), spent)
                        : budgetCard(budget, spent));
            }
            boolean noActivity = displayNames.isEmpty();
            emptyState.setText(noActivity
                    ? "No budgets or expenses for " + month.format(MONTH_FORMAT)
                            + ". Add a category budget to start planning."
                    : "");
            emptyState.setVisible(noActivity);
            emptyState.setManaged(noActivity);
        } catch (SQLException exception) {
            showError("Could not load budgets", exception.getMessage());
        }
    }

    private VBox budgetCard(Budget budget, double spent) {
        double limit = budget.getMonthlyLimit();
        double ratio = spent / limit;
        double remaining = limit - spent;
        boolean exceeded = remaining < 0;

        Label category = new Label(budget.getCategory());
        category.getStyleClass().add("budget-category");

        Button edit = new Button("Edit");
        edit.getStyleClass().add("table-action");
        edit.setOnAction(event -> showBudgetDialog(budget, null));
        Button delete = new Button("Delete");
        delete.getStyleClass().add("table-action-danger");
        delete.setOnAction(event -> confirmDelete(budget));

        HBox actions = new HBox(8, edit, delete);
        HBox heading = new HBox(category, new Region(), actions);
        heading.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(heading.getChildren().get(1), Priority.ALWAYS);

        Label amounts = new Label(settings.formatCurrency(spent) + " spent of "
                + settings.formatCurrency(limit));
        amounts.getStyleClass().add("budget-amounts");

        ProgressBar progress = new ProgressBar(Math.min(1.0, ratio));
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("budget-progress");
        if (exceeded) {
            progress.getStyleClass().add("budget-progress-exceeded");
        }

        Label status = new Label(exceeded
                ? settings.formatCurrency(-remaining) + " over budget"
                : settings.formatCurrency(remaining) + " remaining");
        status.getStyleClass().add(exceeded ? "budget-status-exceeded" : "budget-status");
        Label percentage = new Label(String.format(Locale.US, "%.0f%% used", ratio * 100));
        percentage.getStyleClass().add("budget-percentage");
        HBox summary = new HBox(status, new Region(), percentage);
        HBox.setHgrow(summary.getChildren().get(1), Priority.ALWAYS);

        VBox card = new VBox(12, heading, amounts, progress, summary);
        card.getStyleClass().add("budget-card");
        if (exceeded) {
            card.getStyleClass().add("budget-card-exceeded");
        }
        return card;
    }

    private VBox unbudgetedCard(String category, double spent) {
        Label heading = new Label(category);
        heading.getStyleClass().add("budget-category");
        Label amounts = new Label(settings.formatCurrency(spent) + " spent this month · No budget set");
        amounts.getStyleClass().add("budget-amounts");
        Button add = new Button("Set budget");
        add.getStyleClass().add("table-action");
        add.setOnAction(event -> showBudgetDialog(null, category));
        VBox card = new VBox(12, heading, amounts, add);
        card.getStyleClass().add("budget-card");
        return card;
    }

    private void showBudgetDialog(Budget existing, String suggestedCategory) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Add Monthly Budget" : "Edit Monthly Budget");

        TextField category = new TextField();
        category.setPromptText("Category");
        if (existing != null) {
            category.setText(existing.getCategory());
        } else if (suggestedCategory != null) {
            category.setText(suggestedCategory);
        }
        TextField amount = new TextField();
        amount.setPromptText("Monthly limit");
        if (existing != null) {
            amount.setText(Double.toString(existing.getMonthlyLimit()));
        }
        Label month = new Label(selectedMonth().format(MONTH_FORMAT));
        Label error = new Label();
        error.getStyleClass().add("form-error");
        Button save = new Button(existing == null ? "Create Budget" : "Save Changes");
        save.getStyleClass().add("primary-button");
        save.setMaxWidth(Double.MAX_VALUE);

        save.setOnAction(event -> {
            try {
                double limit = Double.parseDouble(amount.getText().trim());
                Budget budget = new Budget(existing == null ? 0 : existing.getId(),
                        category.getText(), limit, existing == null ? selectedMonth() : existing.getMonth());
                if (existing == null) {
                    service.addBudget(budget);
                } else {
                    service.updateBudget(budget);
                }
                dialog.close();
                refreshBudgets();
            } catch (NumberFormatException exception) {
                error.setText("Enter a valid monthly limit.");
            } catch (SQLException | IllegalArgumentException exception) {
                error.setText(exception.getMessage());
            }
        });

        VBox content = new VBox(12,
                new Label(existing == null ? "New monthly budget" : "Update monthly budget"),
                new Label("Category"), category,
                new Label("Month"), month,
                new Label("Monthly limit"), amount,
                error, save);
        content.setPadding(new Insets(24));
        content.getStyleClass().add("dialog-surface");
        if ("LIGHT".equals(settings.getTheme())) {
            content.getStyleClass().add("theme-light");
        }
        Scene scene = new Scene(content, 380, 350);
        scene.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }

    private void confirmDelete(Budget budget) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(owner);
        confirmation.setTitle("Delete budget");
        confirmation.setHeaderText("Delete the " + budget.getCategory() + " budget?");
        confirmation.setContentText("This removes the budget for "
                + budget.getMonth().format(MONTH_FORMAT)
                + ". Transactions will not be changed.");
        ButtonType delete = new ButtonType("Delete Budget", ButtonBar.ButtonData.OK_DONE);
        confirmation.getButtonTypes().setAll(delete, ButtonType.CANCEL);
        styleDialog(confirmation);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != delete) {
            return;
        }
        try {
            service.deleteBudget(budget.getId());
            refreshBudgets();
        } catch (SQLException exception) {
            showError("Could not delete budget", exception.getMessage());
        }
    }

    private YearMonth selectedMonth() {
        LocalDate selected = monthPicker.getValue();
        return YearMonth.from(selected == null ? LocalDate.now() : selected);
    }

    private String normalize(String category) {
        return category.toLowerCase(Locale.ROOT);
    }

    private void showError(String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("Budget Error");
        alert.setHeaderText(header);
        alert.setContentText(message);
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
