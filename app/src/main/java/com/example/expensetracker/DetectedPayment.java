package com.example.expensetracker;

public class DetectedPayment {

    private String sourceApp;
    private String title;
    private double amount;
    private long dateMillis;
    private String previewText;
    private String fingerprint;

    public DetectedPayment(String sourceApp, String title, double amount, long dateMillis,
                           String previewText, String fingerprint) {
        this.sourceApp = sourceApp;
        this.title = title;
        this.amount = amount;
        this.dateMillis = dateMillis;
        this.previewText = previewText;
        this.fingerprint = fingerprint;
    }

    public String getSourceApp() {
        return sourceApp;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public long getDateMillis() {
        return dateMillis;
    }

    public void setDateMillis(long dateMillis) {
        this.dateMillis = dateMillis;
    }

    public String getPreviewText() {
        return previewText;
    }

    public String getFingerprint() {
        return fingerprint;
    }
}
