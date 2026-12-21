package com.penny.views;

import com.penny.database.Database;
import com.penny.services.SettingsService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SettingsView extends VBox {

    private final Stage owner;
    private final SettingsService settings;
    private final Runnable onSettingsChanged;
    private final Runnable onDataReset;

    public SettingsView(
            Stage owner,
            SettingsService settings,
            Runnable onSettingsChanged,
            Runnable onDataReset) {
        this.owner = owner;
        this.settings = settings;
        this.onSettingsChanged = onSettingsChanged;
        this.onDataReset = onDataReset;
        setSpacing(22);
        setPadding(new Insets(30));

        Label title = new Label("Settings");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Personalize Penny and manage your local data.");
        subtitle.getStyleClass().add("subtitle");

        ComboBox<CurrencyOption> currency = new ComboBox<>();
        List<CurrencyOption> currencies = new ArrayList<>();
        for (Map.Entry<String, String> entry : settings.getCurrencies().entrySet()) {
            currencies.add(new CurrencyOption(entry.getKey(), entry.getValue()));
        }
        currency.getItems().setAll(currencies);
        currency.setValue(currencies.stream()
                .filter(option -> option.code().equals(settings.getCurrencyCode()))
                .findFirst().orElseThrow());
        currency.valueProperty().addListener((observable, previous, selected) -> {
            if (selected == null || selected.code().equals(settings.getCurrencyCode())) {
                return;
            }
            try {
                settings.setCurrencyCode(selected.code());
                onSettingsChanged.run();
            } catch (SQLException exception) {
                showError("Could not save currency preference", exception);
                currency.setValue(findCurrency(currencies, settings.getCurrencyCode()));
            }
        });

        ComboBox<ThemeOption> theme = new ComboBox<>();
        theme.getItems().setAll(new ThemeOption("DARK", "Dark"),
                new ThemeOption("LIGHT", "Light"));
        theme.setValue(settings.getTheme().equals("LIGHT")
                ? theme.getItems().get(1) : theme.getItems().get(0));
        theme.valueProperty().addListener((observable, previous, selected) -> {
            if (selected == null || selected.code().equals(settings.getTheme())) {
                return;
            }
            try {
                settings.setTheme(selected.code());
                onSettingsChanged.run();
            } catch (SQLException exception) {
                showError("Could not save theme preference", exception);
                theme.setValue(settings.getTheme().equals("LIGHT")
                        ? theme.getItems().get(1) : theme.getItems().get(0));
            }
        });

        VBox preferences = settingsSection("Preferences",
                "Choose how Penny displays your financial data.",
                settingRow("Currency", "Used throughout balances, transactions, and budgets.", currency),
                new Separator(),
                settingRow("Appearance", "Choose the theme that feels comfortable to use.", theme));

        VBox about = settingsSection("About Penny",
                "Application details and platform information.",
                infoRow("Application", "Penny Personal Finance"),
                new Separator(),
                infoRow("Version", "1.0.0"),
                new Separator(),
                infoRow("Technology", "Java 21 · JavaFX 21 · SQLite"));

        Button reset = new Button("Reset financial data");
        reset.getStyleClass().add("danger-button");
        reset.setOnAction(event -> confirmReset());
        VBox resetSection = settingsSection("Data management",
                "Reset Penny's locally stored financial records.",
                settingRow("Reset financial data",
                        "This cannot be undone. Your app preferences will not be changed.",
                        reset));

        getChildren().addAll(title, subtitle, preferences, about, resetSection);
    }

    private VBox settingsSection(
            String title, String description, javafx.scene.Node... contents) {
        Label heading = new Label(title);
        heading.getStyleClass().add("section-title");
        Label detail = new Label(description);
        detail.getStyleClass().add("settings-section-description");
        VBox section = new VBox(18);
        section.getStyleClass().addAll("section-card", "settings-card");
        section.getChildren().addAll(heading, detail);
        VBox rows = new VBox();
        rows.getStyleClass().add("settings-rows");
        rows.getChildren().addAll(contents);
        section.getChildren().add(rows);
        return section;
    }

    private HBox settingRow(
            String title, String description, javafx.scene.control.Control control) {
        Label name = new Label(title);
        name.getStyleClass().add("settings-row-title");
        Label detail = new Label(description);
        detail.getStyleClass().add("settings-row-description");
        detail.setWrapText(true);
        VBox labels = new VBox(5, name, detail);
        labels.setMaxWidth(480);
        control.setPrefWidth(280);
        control.setMaxWidth(320);
        HBox row = new HBox(24, labels, new Region(), control);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(labels, Priority.ALWAYS);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
        row.getStyleClass().add("settings-row");
        return row;
    }

    private HBox settingRow(
            String title, String description, javafx.scene.Node... controls) {
        Label name = new Label(title);
        name.getStyleClass().add("settings-row-title");
        Label detail = new Label(description);
        detail.getStyleClass().add("settings-row-description");
        detail.setWrapText(true);
        VBox labels = new VBox(5, name, detail);
        labels.setMaxWidth(480);
        HBox actions = new HBox(10, controls);
        actions.setAlignment(Pos.CENTER_RIGHT);
        HBox row = new HBox(24, labels, new Region(), actions);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(labels, Priority.ALWAYS);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
        row.getStyleClass().add("settings-row");
        return row;
    }

    private HBox infoRow(String labelText, String valueText) {
        Label label = new Label(labelText);
        label.getStyleClass().add("settings-info-label");
        Label value = new Label(valueText);
        value.getStyleClass().add("settings-info-value");
        HBox row = new HBox(label, new Region(), value);
        HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
        return row;
    }

    private CurrencyOption findCurrency(List<CurrencyOption> currencies, String code) {
        return currencies.stream().filter(option -> option.code().equals(code))
                .findFirst().orElseThrow();
    }

    private void confirmReset() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Reset all financial data");

        Label warning = new Label(
                "This permanently deletes all transactions and monthly budgets from Penny. "
                        + "This action cannot be undone. Your currency and theme settings will remain.");
        warning.setWrapText(true);
        warning.getStyleClass().add("reset-warning");
        TextField confirmation = new TextField();
        confirmation.setPromptText("Type RESET to confirm");
        VBox content = new VBox(14, warning, confirmation);
        content.setPadding(new Insets(20));

        ButtonType reset = new ButtonType("Delete all financial data", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = ButtonType.CANCEL;
        DialogPane pane = dialog.getDialogPane();
        pane.setContent(content);
        pane.getButtonTypes().setAll(reset, cancel);
        pane.getStylesheets().add(getClass().getResource("/styles/main.css").toExternalForm());
        if ("LIGHT".equals(settings.getTheme())) {
            pane.getStyleClass().add("theme-light");
        }
        Button resetButton = (Button) pane.lookupButton(reset);
        resetButton.getStyleClass().add("danger-button");
        resetButton.setDisable(true);
        confirmation.textProperty().addListener((observable, oldValue, newValue) ->
                resetButton.setDisable(!"RESET".equals(newValue)));
        dialog.setResultConverter(button -> button);

        if (dialog.showAndWait().orElse(cancel) != reset) {
            return;
        }
        try {
            Database.resetFinancialData();
            onDataReset.run();
        } catch (SQLException exception) {
            showError("Could not reset financial data", exception);
        }
    }

    private void showError(String header, SQLException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle("Settings Error");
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

    private record CurrencyOption(String code, String label) {
        @Override
        public String toString() {
            return code + " — " + label;
        }
    }

    private record ThemeOption(String code, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
