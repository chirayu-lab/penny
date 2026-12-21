package com.penny.services;

import com.penny.database.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class SettingsService {

    private static final Map<String, String> CURRENCIES;

    static {
        Map<String, String> currencies = new LinkedHashMap<>();
        currencies.put("INR", "₹");
        currencies.put("USD", "$");
        currencies.put("EUR", "€");
        currencies.put("GBP", "£");
        currencies.put("JPY", "¥");
        CURRENCIES = Collections.unmodifiableMap(currencies);
    }

    private String currencyCode = "INR";
    private String theme = "DARK";

    public void load() throws SQLException {
        String sql = "SELECT setting_key, setting_value FROM app_settings";
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                String key = result.getString("setting_key");
                String value = result.getString("setting_value");
                if ("currency".equals(key)) {
                    requireCurrency(value);
                    currencyCode = value;
                } else if ("theme".equals(key)) {
                    requireTheme(value);
                    theme = value;
                }
            }
        }
    }

    public void setCurrencyCode(String value) throws SQLException {
        requireCurrency(value);
        save("currency", value);
        currencyCode = value;
    }

    public void setTheme(String value) throws SQLException {
        requireTheme(value);
        save("theme", value);
        theme = value;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getCurrencySymbol() {
        return CURRENCIES.get(currencyCode);
    }

    public String formatCurrency(double amount) {
        return getCurrencySymbol() + String.format(Locale.US, "%,.2f", amount);
    }

    public String getTheme() {
        return theme;
    }

    public Map<String, String> getCurrencies() {
        return CURRENCIES;
    }

    private void save(String key, String value) throws SQLException {
        String sql = """
                INSERT INTO app_settings (setting_key, setting_value)
                VALUES (?, ?)
                ON CONFLICT(setting_key) DO UPDATE
                SET setting_value = excluded.setting_value
                """;
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, key);
            statement.setString(2, value);
            statement.executeUpdate();
        }
    }

    private void requireCurrency(String value) throws SQLException {
        if (!CURRENCIES.containsKey(value)) {
            throw new SQLException("Unsupported currency setting: " + value);
        }
    }

    private void requireTheme(String value) throws SQLException {
        if (!"DARK".equals(value) && !"LIGHT".equals(value)) {
            throw new SQLException("Unsupported theme setting: " + value);
        }
    }
}
