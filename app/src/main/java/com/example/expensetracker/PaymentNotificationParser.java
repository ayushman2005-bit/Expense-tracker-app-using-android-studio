package com.example.expensetracker;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PaymentNotificationParser {

    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?:rs\\.?|inr|\\x{20B9})\\s*([0-9][0-9,]*(?:\\.\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern MERCHANT_PATTERN = Pattern.compile(
            "\\b(?:to|at|for)\\s+([a-z0-9][a-z0-9 .&'_-]{2,40})",
            Pattern.CASE_INSENSITIVE);

    private PaymentNotificationParser() {
    }

    public static DetectedPayment parse(Context context, StatusBarNotification sbn) {
        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) {
            return null;
        }

        Bundle extras = notification.extras;
        String title = flattenCharSequence(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = flattenCharSequence(extras.getCharSequence(Notification.EXTRA_TEXT));
        String bigText = flattenCharSequence(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));

        String combined = joinParts(title, text, bigText).trim();
        if (combined.isEmpty()) {
            return null;
        }

        String normalized = combined.toLowerCase(Locale.ROOT);
        if (!looksLikeOutgoingPayment(normalized)) {
            return null;
        }

        Matcher amountMatcher = AMOUNT_PATTERN.matcher(combined);
        if (!amountMatcher.find()) {
            return null;
        }

        double amount = parseAmount(amountMatcher.group(1));
        if (amount <= 0d) {
            return null;
        }

        String sourceApp = resolveAppLabel(context, sbn.getPackageName());
        String merchant = extractMerchant(combined, sourceApp, title);
        String preview = combined.length() > 140 ? combined.substring(0, 140) + "..." : combined;
        String fingerprint = buildFingerprint(sbn.getPackageName(), merchant, amount, combined);

        return new DetectedPayment(
                sourceApp,
                merchant,
                amount,
                sbn.getPostTime(),
                preview,
                fingerprint
        );
    }

    private static boolean looksLikeOutgoingPayment(String normalized) {
        boolean hasActionKeyword = normalized.contains("paid")
                || normalized.contains("debited")
                || normalized.contains("spent")
                || normalized.contains("sent")
                || normalized.contains("payment")
                || normalized.contains("purchase")
                || normalized.contains("upi");

        boolean hasIncomingKeyword = normalized.contains("credited")
                || normalized.contains("received")
                || normalized.contains("refund")
                || normalized.contains("cashback")
                || normalized.contains("deposited")
                || normalized.contains("collect request");

        return hasActionKeyword && !hasIncomingKeyword;
    }

    private static String extractMerchant(String combined, String sourceApp, String title) {
        Matcher merchantMatcher = MERCHANT_PATTERN.matcher(combined);
        if (merchantMatcher.find()) {
            return cleanupMerchant(merchantMatcher.group(1));
        }

        if (!title.isEmpty() && !title.equalsIgnoreCase(sourceApp)) {
            return cleanupMerchant(title);
        }

        return "Online payment";
    }

    private static String cleanupMerchant(String rawValue) {
        String cleaned = rawValue
                .replaceAll("\\s+", " ")
                .replaceAll("[.:,;-]+$", "")
                .trim();
        if (cleaned.isEmpty()) {
            return "Online payment";
        }
        if (cleaned.length() > 40) {
            cleaned = cleaned.substring(0, 40).trim();
        }
        return cleaned;
    }

    private static double parseAmount(String rawValue) {
        try {
            return Double.parseDouble(rawValue.replace(",", ""));
        } catch (NumberFormatException exception) {
            return 0d;
        }
    }

    private static String resolveAppLabel(Context context, String packageName) {
        PackageManager packageManager = context.getPackageManager();
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
            CharSequence label = packageManager.getApplicationLabel(info);
            return label == null ? packageName : label.toString();
        } catch (PackageManager.NameNotFoundException exception) {
            return packageName;
        }
    }

    private static String flattenCharSequence(CharSequence value) {
        if (value == null) {
            return "";
        }
        return value.toString().replace('\n', ' ').trim();
    }

    private static String joinParts(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.trim().isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }
        return builder.toString();
    }

    private static String buildFingerprint(String packageName, String merchant, double amount,
                                           String combinedText) {
        String compact = combinedText.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        if (compact.length() > 60) {
            compact = compact.substring(0, 60);
        }
        return packageName + "|" + merchant.toLowerCase(Locale.ROOT) + "|" + amount + "|" + compact;
    }
}
