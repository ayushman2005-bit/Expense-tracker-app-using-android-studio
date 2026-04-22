package com.example.expensetracker;

public class Expense {

    private String title;
    private double amount;
    private long dateMillis;

    public Expense(String title, double amount, long dateMillis) {
        this.title = title;
        this.amount = amount;
        this.dateMillis = dateMillis;
    }

    public String getTitle() {
        return title;
    }

    public double getAmount() {
        return amount;
    }

    public long getDateMillis() {
        return dateMillis;
    }

    public void setDateMillis(long dateMillis) {
        this.dateMillis = dateMillis;
    }
}
