package com.example.expensetracker;

public class MonthSummary {

    private final String label;
    private double total;
    private final int sortKey;
    private int itemCount;

    public MonthSummary(String label, double total, int sortKey) {
        this.label = label;
        this.total = total;
        this.sortKey = sortKey;
    }

    public String getLabel() {
        return label;
    }

    public double getTotal() {
        return total;
    }

    public int getSortKey() {
        return sortKey;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void addAmount(double amount) {
        this.total += amount;
        this.itemCount++;
    }
}
