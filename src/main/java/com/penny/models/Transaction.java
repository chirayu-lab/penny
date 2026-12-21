
package com.penny.models;

import java.time.LocalDate;

public class Transaction {

    private int id;
    private String title;
    private String category;
    private double amount;
    private String type;
    private LocalDate date;
    private String description;

    public Transaction(
            int id,
            String title,
            String category,
            double amount,
            String type,
            LocalDate date,
            String description) {

        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.type = type;
        this.date = date;
        this.description = description;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public double getAmount() { return amount; }
    public String getType() { return type; }
    public LocalDate getDate() { return date; }
    public String getDescription() { return description; }
}
