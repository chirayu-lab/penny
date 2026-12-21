
package com.penny.views;

import com.penny.models.Transaction;
import com.penny.services.SettingsService;
import com.penny.services.TransactionService;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;

public class AddTransactionView {

    private final SettingsService settings;
    private final TransactionService service =
        new TransactionService();

    public AddTransactionView() {
        this(new SettingsService());
    }

    public AddTransactionView(SettingsService settings) {
        this.settings = settings;
    }

    public void show(Stage owner, Runnable onSaved) {
        show(owner, null, onSaved);
    }

    public void show(Stage owner, Transaction transaction, Runnable onSaved) {

        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        boolean editing = transaction != null;
        dialog.setTitle(editing ? "Edit Transaction" : "Add Transaction");

        Label heading = new Label(editing ? "Edit Transaction" : "New Transaction");
        heading.getStyleClass().add("page-title");

        TextField title = new TextField();
        title.setPromptText("Transaction title");
        if (editing) {
            title.setText(transaction.getTitle());
        }

        TextField amount = new TextField();
        amount.setPromptText("Amount (" + settings.getCurrencySymbol() + ")");
        if (editing) {
            amount.setText(Double.toString(transaction.getAmount()));
        }

        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("EXPENSE", "INCOME");
        type.setValue("EXPENSE");
        if (editing) {
            type.setValue(transaction.getType());
        }

        ComboBox<String> category = new ComboBox<>();
        category.getItems().addAll(
            "Food", "Transport", "Shopping",
            "Entertainment", "Utilities",
            "Salary", "Freelance", "Other"
        );
        category.setValue("Food");
        if (editing) {
            if (!category.getItems().contains(transaction.getCategory())) {
                category.getItems().add(transaction.getCategory());
            }
            category.setValue(transaction.getCategory());
        }

        DatePicker date = new DatePicker(LocalDate.now());
        if (editing) {
            date.setValue(transaction.getDate());
        }

        TextArea description = new TextArea();
        description.setPromptText("Description (optional)");
        description.setPrefRowCount(3);
        if (editing && transaction.getDescription() != null) {
            description.setText(transaction.getDescription());
        }

        Button save = new Button(editing ? "Save Changes" : "Save Transaction");
        save.getStyleClass().add("primary-button");

        save.setMaxWidth(Double.MAX_VALUE);

        save.setOnAction(event -> {

            try {

                String transactionTitle = title.getText().trim();
                String amountText = amount.getText().trim();

                if (transactionTitle.isEmpty()) {
                    showError("Please enter a title.");
                    return;
                }

                if (date.getValue() == null) {
                    showError("Please select a date.");
                    return;
                }

                double value = Double.parseDouble(amountText);

                if (!Double.isFinite(value) || value <= 0) {
                    showError("Enter a valid positive amount.");
                    return;
                }

                Transaction savedTransaction = new Transaction(
                    editing ? transaction.getId() : 0,
                    transactionTitle,
                    category.getValue(),
                    value,
                    type.getValue(),
                    date.getValue(),
                    description.getText().trim()
                );

                if (editing) {
                    service.updateTransaction(savedTransaction);
                } else {
                    service.addTransaction(savedTransaction);
                }

                onSaved.run();
                dialog.close();

            } catch (NumberFormatException e) {
                showError("Please enter a valid amount.");
            } catch (Exception e) {
                showError("Could not save transaction: " + e.getMessage());
            }
        });

        VBox root = new VBox(15,
            heading,
            new Label("Title"), title,
            new Label("Amount"), amount,
            new Label("Type"), type,
            new Label("Category"), category,
            new Label("Date"), date,
            new Label("Description"), description,
            save
        );

        root.setPadding(new Insets(25));
        root.getStyleClass().add("dialog-surface");
        if ("LIGHT".equals(settings.getTheme())) {
            root.getStyleClass().add("theme-light");
        }

        Scene scene = new Scene(root, 420, 650);
        scene.getStylesheets().add(
            getClass().getResource("/styles/main.css").toExternalForm()
        );

        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText("Invalid Transaction");
        alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles/main.css").toExternalForm());
        if ("LIGHT".equals(settings.getTheme())) {
            alert.getDialogPane().getStyleClass().add("theme-light");
        }
        alert.showAndWait();
    }
}
