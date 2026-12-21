
package com.penny.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    public static Connection connect() throws SQLException {
        String databasePath = System.getProperty("penny.db.path", "penny.db");
        return DriverManager.getConnection("jdbc:sqlite:" + databasePath);
    }

    public static void initialize() {

        String transactions = """
            CREATE TABLE IF NOT EXISTS transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                amount REAL NOT NULL,
                type TEXT NOT NULL CHECK(type IN ('INCOME', 'EXPENSE')),
                transaction_date TEXT NOT NULL,
                description TEXT
            );
        """;

        String budgets = """
            CREATE TABLE IF NOT EXISTS budgets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                category TEXT NOT NULL,
                monthly_limit REAL NOT NULL,
                month TEXT NOT NULL,
                UNIQUE(category, month)
            );
        """;

        String settings = """
            CREATE TABLE IF NOT EXISTS app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            );
        """;

        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {

            statement.execute(transactions);
            statement.execute(budgets);
            statement.execute(settings);

            System.out.println("Penny database initialized!");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void resetFinancialData() throws SQLException {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM transactions");
                statement.executeUpdate("DELETE FROM budgets");
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }
}
