package com.penny.services;

import com.penny.database.Database;
import com.penny.models.Budget;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BudgetService {

    public List<Budget> getBudgets(YearMonth month) throws SQLException {
        String sql = """
                SELECT id, category, monthly_limit, month
                FROM budgets
                WHERE month = ?
                ORDER BY category COLLATE NOCASE
                """;
        List<Budget> budgets = new ArrayList<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, month.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    budgets.add(new Budget(
                            result.getInt("id"),
                            result.getString("category"),
                            result.getDouble("monthly_limit"),
                            YearMonth.parse(result.getString("month"))));
                }
            }
        }
        return budgets;
    }

    public Map<String, Double> getExpenseTotals(YearMonth month) throws SQLException {
        String sql = """
                SELECT category, SUM(amount) AS spent
                FROM transactions
                WHERE type = 'EXPENSE'
                  AND transaction_date >= ?
                  AND transaction_date < ?
                GROUP BY category
                ORDER BY category COLLATE NOCASE
                """;
        Map<String, Double> totals = new LinkedHashMap<>();
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, month.atDay(1).toString());
            statement.setString(2, month.plusMonths(1).atDay(1).toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    totals.put(result.getString("category"), result.getDouble("spent"));
                }
            }
        }
        return totals;
    }

    public void addBudget(Budget budget) throws SQLException {
        validate(budget);
        String sql = """
                INSERT INTO budgets (category, monthly_limit, month)
                VALUES (?, ?, ?)
                """;
        try (Connection connection = Database.connect()) {
            ensureCategoryAvailable(connection, budget, 0);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, budget.getCategory().trim());
                statement.setDouble(2, budget.getMonthlyLimit());
                statement.setString(3, budget.getMonth().toString());
                statement.executeUpdate();
            }
        }
    }

    public void updateBudget(Budget budget) throws SQLException {
        validate(budget);
        String sql = """
                UPDATE budgets
                SET category = ?, monthly_limit = ?, month = ?
                WHERE id = ?
                """;
        try (Connection connection = Database.connect()) {
            ensureCategoryAvailable(connection, budget, budget.getId());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, budget.getCategory().trim());
                statement.setDouble(2, budget.getMonthlyLimit());
                statement.setString(3, budget.getMonth().toString());
                statement.setInt(4, budget.getId());
                if (statement.executeUpdate() == 0) {
                    throw new SQLException("Budget not found.");
                }
            }
        }
    }

    public void deleteBudget(int id) throws SQLException {
        try (Connection connection = Database.connect();
             PreparedStatement statement =
                     connection.prepareStatement("DELETE FROM budgets WHERE id = ?")) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) {
                throw new SQLException("Budget not found.");
            }
        }
    }

    private void ensureCategoryAvailable(Connection connection, Budget budget, int excludedId)
            throws SQLException {
        String sql = """
                SELECT 1 FROM budgets
                WHERE month = ?
                  AND category = ? COLLATE NOCASE
                  AND id <> ?
                LIMIT 1
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, budget.getMonth().toString());
            statement.setString(2, budget.getCategory().trim());
            statement.setInt(3, excludedId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    throw new SQLException("A budget already exists for this category and month.");
                }
            }
        }
    }

    private void validate(Budget budget) {
        if (budget.getCategory() == null || budget.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Enter a category.");
        }
        if (!Double.isFinite(budget.getMonthlyLimit()) || budget.getMonthlyLimit() <= 0) {
            throw new IllegalArgumentException("Enter a valid positive monthly limit.");
        }
        if (budget.getMonth() == null) {
            throw new IllegalArgumentException("Select a month.");
        }
    }
}
