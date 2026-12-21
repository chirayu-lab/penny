
package com.penny.services;

import com.penny.database.Database;
import com.penny.models.Transaction;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionService {

    public void addTransaction(Transaction transaction) throws SQLException {

        String sql = """
            INSERT INTO transactions
            (title, category, amount, type, transaction_date, description)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTitle());
            statement.setString(2, transaction.getCategory());
            statement.setDouble(3, transaction.getAmount());
            statement.setString(4, transaction.getType());
            statement.setString(5, transaction.getDate().toString());
            statement.setString(6, transaction.getDescription());

            statement.executeUpdate();
        }
    }

    public List<Transaction> getAllTransactions() throws SQLException {

        List<Transaction> transactions = new ArrayList<>();

        String sql = """
            SELECT * FROM transactions
            ORDER BY transaction_date DESC, id DESC
            """;

        try (Connection connection = Database.connect();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {

            while (result.next()) {

                transactions.add(new Transaction(
                    result.getInt("id"),
                    result.getString("title"),
                    result.getString("category"),
                    result.getDouble("amount"),
                    result.getString("type"),
                    LocalDate.parse(result.getString("transaction_date")),
                    result.getString("description")
                ));
            }
        }

        return transactions;
    }

    public void updateTransaction(Transaction transaction) throws SQLException {

        String sql = """
            UPDATE transactions
            SET title = ?, category = ?, amount = ?, type = ?,
                transaction_date = ?, description = ?
            WHERE id = ?
            """;

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTitle());
            statement.setString(2, transaction.getCategory());
            statement.setDouble(3, transaction.getAmount());
            statement.setString(4, transaction.getType());
            statement.setString(5, transaction.getDate().toString());
            statement.setString(6, transaction.getDescription());
            statement.setInt(7, transaction.getId());

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Transaction not found.");
            }
        }
    }

    public void deleteTransaction(int id) throws SQLException {

        String sql = "DELETE FROM transactions WHERE id = ?";

        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Transaction not found.");
            }
        }
    }
}
