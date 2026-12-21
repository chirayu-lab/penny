package com.penny.models;

import java.time.YearMonth;

public class Budget {

    private final int id;
    private final String category;
    private final double monthlyLimit;
    private final YearMonth month;

    public Budget(int id, String category, double monthlyLimit, YearMonth month) {
        this.id = id;
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.month = month;
    }

    public int getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public YearMonth getMonth() {
        return month;
    }
}
