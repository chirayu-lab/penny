package com.penny.services;

import com.penny.database.Database;
import com.penny.models.Budget;
import com.penny.models.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BudgetAndSettingsServiceTest {

    @TempDir
    Path tempDirectory;

    private String previousDatabasePath;

    @BeforeEach
    void createIsolatedDatabase() {
        previousDatabasePath = System.getProperty("penny.db.path");
        System.setProperty("penny.db.path", tempDirectory.resolve("test.db").toString());
        Database.initialize();
    }

    @AfterEach
    void restoreDatabasePath() {
        if (previousDatabasePath == null) {
            System.clearProperty("penny.db.path");
        } else {
            System.setProperty("penny.db.path", previousDatabasePath);
        }
    }

    @Test
    void expenseTotalsUseOnlyExpensesWithinSelectedMonth() throws SQLException {
        TransactionService transactions = new TransactionService();
        transactions.addTransaction(transaction("Food", 25, "EXPENSE", LocalDate.of(2026, 5, 4)));
        transactions.addTransaction(transaction("Food", 10, "INCOME", LocalDate.of(2026, 5, 5)));
        transactions.addTransaction(transaction("Food", 8, "EXPENSE", LocalDate.of(2026, 6, 1)));
        transactions.addTransaction(transaction("Travel", 12, "EXPENSE", LocalDate.of(2026, 5, 30)));

        Map<String, Double> totals =
                new BudgetService().getExpenseTotals(YearMonth.of(2026, 5));

        assertEquals(Map.of("Food", 25.0, "Travel", 12.0), totals);
    }

    @Test
    void budgetsCanBeManagedWithoutDuplicateCaseInsensitiveCategoriesPerMonth()
            throws SQLException {
        BudgetService budgets = new BudgetService();
        YearMonth may = YearMonth.of(2026, 5);
        budgets.addBudget(new Budget(0, "Food", 500, may));
        assertThrows(SQLException.class,
                () -> budgets.addBudget(new Budget(0, "food", 600, may)));
        budgets.addBudget(new Budget(0, "food", 600, may.plusMonths(1)));

        List<Budget> mayBudgets = budgets.getBudgets(may);
        Budget original = mayBudgets.getFirst();
        budgets.updateBudget(new Budget(original.getId(), "Groceries", 700, may));
        assertEquals("Groceries", budgets.getBudgets(may).getFirst().getCategory());

        budgets.deleteBudget(original.getId());
        assertEquals(List.of(), budgets.getBudgets(may));
        assertEquals(1, budgets.getBudgets(may.plusMonths(1)).size());
    }

    @Test
    void settingsPersistAndFinancialResetPreservesPreferences() throws SQLException {
        SettingsService settings = new SettingsService();
        settings.load();
        assertEquals("INR", settings.getCurrencyCode());
        assertEquals("DARK", settings.getTheme());
        settings.setCurrencyCode("USD");
        settings.setTheme("LIGHT");

        TransactionService transactions = new TransactionService();
        transactions.addTransaction(transaction("Food", 25, "EXPENSE", LocalDate.now()));
        BudgetService budgets = new BudgetService();
        budgets.addBudget(new Budget(0, "Food", 500, YearMonth.now()));

        Database.resetFinancialData();

        SettingsService reloaded = new SettingsService();
        reloaded.load();
        assertEquals("USD", reloaded.getCurrencyCode());
        assertEquals("LIGHT", reloaded.getTheme());
        assertEquals(List.of(), transactions.getAllTransactions());
        assertEquals(List.of(), budgets.getBudgets(YearMonth.now()));
    }

    private Transaction transaction(String category, double amount, String type, LocalDate date) {
        return new Transaction(0, category, category, amount, type, date, null);
    }
}
