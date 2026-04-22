package com.example.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class PaymentDetectionStore {

    private static final String PREFS_NAME = "payment_detection";
    private static final String KEY_PENDING = "pending_detected_payments";
    private static final String KEY_RECENT = "recent_payment_fingerprints";
    private static final long DEDUPE_WINDOW_MS = 3L * 60L * 1000L;
    private static final long RECENT_RETENTION_MS = 2L * 24L * 60L * 60L * 1000L;

    private PaymentDetectionStore() {
    }

    public static synchronized boolean enqueueDetectedPayment(Context context, DetectedPayment payment) {
        SharedPreferences prefs = getPrefs(context);
        Gson gson = new Gson();
        long now = System.currentTimeMillis();

        Map<String, Long> recent = loadRecentFingerprints(prefs, gson);
        purgeOldFingerprints(recent, now);

        Long lastSeen = recent.get(payment.getFingerprint());
        if (lastSeen != null && now - lastSeen < DEDUPE_WINDOW_MS) {
            saveRecentFingerprints(prefs, gson, recent);
            return false;
        }

        recent.put(payment.getFingerprint(), now);
        saveRecentFingerprints(prefs, gson, recent);

        ArrayList<DetectedPayment> pending = loadPendingPayments(prefs, gson);
        pending.add(payment);
        savePendingPayments(prefs, gson, pending);
        return true;
    }

    public static synchronized ArrayList<DetectedPayment> getPendingPayments(Context context) {
        SharedPreferences prefs = getPrefs(context);
        return loadPendingPayments(prefs, new Gson());
    }

    public static synchronized int getPendingCount(Context context) {
        return getPendingPayments(context).size();
    }

    public static synchronized void removeFirstPendingPayment(Context context) {
        SharedPreferences prefs = getPrefs(context);
        Gson gson = new Gson();
        ArrayList<DetectedPayment> pending = loadPendingPayments(prefs, gson);
        if (!pending.isEmpty()) {
            pending.remove(0);
            savePendingPayments(prefs, gson, pending);
        }
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static ArrayList<DetectedPayment> loadPendingPayments(SharedPreferences prefs, Gson gson) {
        String json = prefs.getString(KEY_PENDING, null);
        Type type = new TypeToken<ArrayList<DetectedPayment>>() {}.getType();
        ArrayList<DetectedPayment> pending = gson.fromJson(json, type);
        return pending == null ? new ArrayList<>() : pending;
    }

    private static void savePendingPayments(SharedPreferences prefs, Gson gson,
                                            ArrayList<DetectedPayment> pending) {
        prefs.edit().putString(KEY_PENDING, gson.toJson(pending)).apply();
    }

    private static Map<String, Long> loadRecentFingerprints(SharedPreferences prefs, Gson gson) {
        String json = prefs.getString(KEY_RECENT, null);
        Type type = new TypeToken<HashMap<String, Long>>() {}.getType();
        Map<String, Long> recent = gson.fromJson(json, type);
        return recent == null ? new HashMap<>() : recent;
    }

    private static void saveRecentFingerprints(SharedPreferences prefs, Gson gson,
                                               Map<String, Long> recent) {
        prefs.edit().putString(KEY_RECENT, gson.toJson(recent)).apply();
    }

    private static void purgeOldFingerprints(Map<String, Long> recent, long now) {
        Iterator<Map.Entry<String, Long>> iterator = recent.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Long> entry = iterator.next();
            if (now - entry.getValue() > RECENT_RETENTION_MS) {
                iterator.remove();
            }
        }
    }
}
