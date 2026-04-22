package com.example.expensetracker;

import android.app.DatePickerDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    EditText etTitle, etAmount, etDate;
    MaterialButton btnAdd, btnTheme, btnPaymentAlerts;
    TextView tvSummaryHeader, tvSummarySubheading, tvPaymentAlertsStatus, tvPaymentAlertsHint;
    RecyclerView rvMonthlySummary;
    View cardHeader, cardEntry, cardPaymentAlerts;
    View orbTop, orbMiddle, orbBottom;

    ArrayList<Expense> expenseList;
    ArrayList<MonthSummary> monthlySummaryList;
    MonthSummaryAdapter monthlySummaryAdapter;
    Calendar selectedCalendar;
    DateFormat inputDateFormat;
    DateFormat monthLabelFormat;
    ActivityResultLauncher<Intent> expensesLauncher;
    boolean isPaymentReviewShowing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        ThemePreferenceManager.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        btnAdd = findViewById(R.id.btnAdd);
        btnTheme = findViewById(R.id.btnTheme);
        tvSummaryHeader = findViewById(R.id.tvSummaryHeader);
        tvSummarySubheading = findViewById(R.id.tvSummarySubheading);
        tvPaymentAlertsStatus = findViewById(R.id.tvPaymentAlertsStatus);
        tvPaymentAlertsHint = findViewById(R.id.tvPaymentAlertsHint);
        rvMonthlySummary = findViewById(R.id.rvMonthlySummary);
        cardHeader = findViewById(R.id.cardHeader);
        cardEntry = findViewById(R.id.cardEntry);
        cardPaymentAlerts = findViewById(R.id.cardPaymentAlerts);
        btnPaymentAlerts = findViewById(R.id.btnPaymentAlerts);
        orbTop = findViewById(R.id.orbTop);
        orbMiddle = findViewById(R.id.orbMiddle);
        orbBottom = findViewById(R.id.orbBottom);

        expensesLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadData();
                        normalizeLegacyDates();
                        sortExpensesByDate();
                        refreshDashboard();
                    }
                });

        selectedCalendar = Calendar.getInstance();
        inputDateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        monthLabelFormat = new SimpleDateFormat("MMM yyyy", Locale.getDefault());

        setDateToToday();
        etDate.setText(inputDateFormat.format(selectedCalendar.getTime()));
        etDate.setOnClickListener(v -> showDatePicker());

        loadData();
        normalizeLegacyDates();
        sortExpensesByDate();

        monthlySummaryList = new ArrayList<>();
        monthlySummaryAdapter = new MonthSummaryAdapter(monthlySummaryList, this::openMonthExpenses);

        rvMonthlySummary.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvMonthlySummary.setAdapter(monthlySummaryAdapter);

        bindThemeButton();
        bindPaymentAlertsCard();
        startSceneMotion();
        refreshDashboard();

        btnAdd.setOnClickListener(v -> {

            String title = etTitle.getText().toString();
            String amt = etAmount.getText().toString();

            if(title.isEmpty() || amt.isEmpty()){

                Toast.makeText(this,"Enter all fields",Toast.LENGTH_SHORT).show();
                return;

            }

            double amount;
            try {
                amount = Double.parseDouble(amt);
            } catch (NumberFormatException e) {
                Toast.makeText(this,"Enter a valid amount",Toast.LENGTH_SHORT).show();
                return;
            }

            if (amount <= 0) {
                Toast.makeText(this,"Amount must be greater than 0",Toast.LENGTH_SHORT).show();
                return;
            }

            addExpenseEntry(title, amount, selectedCalendar.getTimeInMillis());

            etTitle.setText("");
            etAmount.setText("");
            setDateToToday();
            etDate.setText(inputDateFormat.format(selectedCalendar.getTime()));

        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
        normalizeLegacyDates();
        sortExpensesByDate();
        bindThemeButton();
        bindPaymentAlertsCard();
        refreshDashboard();
        rvMonthlySummary.post(this::maybeShowNextDetectedPaymentDialog);
    }

    private void refreshDashboard() {
        updateMonthlySummary();
        saveData();
    }

    private void saveData(){

        SharedPreferences prefs = getSharedPreferences("expense_data", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        Gson gson = new Gson();

        String json = gson.toJson(expenseList);

        editor.putString("expense_list", json);
        editor.apply();
    }

    private void loadData(){

        SharedPreferences prefs = getSharedPreferences("expense_data", MODE_PRIVATE);

        Gson gson = new Gson();

        String json = prefs.getString("expense_list", null);

        Type type = new TypeToken<ArrayList<Expense>>(){}.getType();

        expenseList = gson.fromJson(json, type);

        if(expenseList == null){
            expenseList = new ArrayList<>();
        }
    }

    private void sortExpensesByDate() {
        Collections.sort(expenseList, (a, b) -> Long.compare(b.getDateMillis(), a.getDateMillis()));
    }

    private void updateMonthlySummary() {
        Map<Integer, MonthSummary> summaryMap = new HashMap<>();

        for (Expense expense : expenseList) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(expense.getDateMillis());
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int key = year * 100 + month;

            MonthSummary summary = summaryMap.get(key);
            if (summary == null) {
                Calendar labelCal = Calendar.getInstance();
                labelCal.set(Calendar.YEAR, year);
                labelCal.set(Calendar.MONTH, month);
                labelCal.set(Calendar.DAY_OF_MONTH, 1);
                normalizeCalendarToStartOfDay(labelCal);

                String label = monthLabelFormat.format(labelCal.getTime());
                summary = new MonthSummary(label, 0, key);
                summaryMap.put(key, summary);
            }

            summary.addAmount(expense.getAmount());
        }

        monthlySummaryList.clear();
        monthlySummaryList.addAll(summaryMap.values());
        Collections.sort(monthlySummaryList, (a, b) -> Integer.compare(b.getSortKey(), a.getSortKey()));
        monthlySummaryAdapter.notifyDataSetChanged();
        if (monthlySummaryList.isEmpty()) {
            tvSummarySubheading.setText("Add an expense above, then your months will open here.");
        } else {
            tvSummarySubheading.setText("Tap any month card to open that month's expenses.");
            rvMonthlySummary.scheduleLayoutAnimation();
        }
    }

    private void showDatePicker() {
        showDatePickerForField(selectedCalendar, etDate);
    }

    private void normalizeCalendarToStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private void setDateToToday() {
        selectedCalendar = Calendar.getInstance();
        normalizeCalendarToStartOfDay(selectedCalendar);
    }

    private void normalizeLegacyDates() {
        long todayMillis = getTodayStartMillis();
        for (Expense expense : expenseList) {
            if (expense.getDateMillis() == 0L) {
                expense.setDateMillis(todayMillis);
            }
        }
    }


    private long getTodayStartMillis() {
        Calendar calendar = Calendar.getInstance();
        normalizeCalendarToStartOfDay(calendar);
        return calendar.getTimeInMillis();
    }

    private void bindThemeButton() {
        btnTheme.setText(ThemePreferenceManager.getToggleLabel(this));
        btnTheme.setOnClickListener(v -> {
            ThemePreferenceManager.toggleTheme(this);
            recreate();
        });
    }

    private void bindPaymentAlertsCard() {
        int pendingCount = PaymentDetectionStore.getPendingCount(this);
        boolean notificationAccessEnabled = isNotificationAccessEnabled();

        if (pendingCount > 0) {
            String status = pendingCount == 1
                    ? "1 detected payment is waiting for review."
                    : pendingCount + " detected payments are waiting for review.";
            tvPaymentAlertsStatus.setText(status);
            tvPaymentAlertsHint.setText("Open them now and edit the title, amount, or date before saving each one.");
            btnPaymentAlerts.setText("Review Now");
        } else if (notificationAccessEnabled) {
            tvPaymentAlertsStatus.setText("Payment detection is on and listening for UPI or bank payment notifications.");
            tvPaymentAlertsHint.setText("When a payment notification is detected, it will queue here and open as a review popup when you launch the app.");
            btnPaymentAlerts.setText("Open Settings");
        } else {
            tvPaymentAlertsStatus.setText("Notification access is off, so online payments cannot be detected yet.");
            tvPaymentAlertsHint.setText("Turn it on once and the app will collect matching payment notifications in the background.");
            btnPaymentAlerts.setText("Enable Alerts");
        }

        View.OnClickListener action = v -> {
            if (PaymentDetectionStore.getPendingCount(this) > 0) {
                maybeShowNextDetectedPaymentDialog();
            } else {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
        };

        btnPaymentAlerts.setOnClickListener(action);
        cardPaymentAlerts.setOnClickListener(action);
    }

    private void startSceneMotion() {
        UiEffects.startFloating(orbTop, 8800L, 16f, 20f);
        UiEffects.startFloating(orbMiddle, 10200L, 12f, 16f);
        UiEffects.startFloating(orbBottom, 9600L, 14f, 18f);

        UiEffects.animateEntrance(cardHeader, 0L, 30f);
        UiEffects.animateEntrance(cardEntry, 120L, 32f);
        UiEffects.animateEntrance(cardPaymentAlerts, 210L, 24f);
        UiEffects.animateEntrance(tvSummaryHeader, 290L, 24f);
        UiEffects.animateEntrance(tvSummarySubheading, 340L, 24f);
        UiEffects.animateEntrance(rvMonthlySummary, 400L, 28f);
    }

    private void maybeShowNextDetectedPaymentDialog() {
        if (isFinishing() || isDestroyed() || isPaymentReviewShowing) {
            return;
        }

        ArrayList<DetectedPayment> pendingPayments = PaymentDetectionStore.getPendingPayments(this);
        if (pendingPayments.isEmpty()) {
            bindPaymentAlertsCard();
            return;
        }

        DetectedPayment payment = pendingPayments.get(0);
        isPaymentReviewShowing = true;

        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_detected_payment, null, false);

        TextView tvDetectedSource = dialogView.findViewById(R.id.tvDetectedSource);
        TextView tvDetectedPreview = dialogView.findViewById(R.id.tvDetectedPreview);
        TextInputEditText etDetectedTitle = dialogView.findViewById(R.id.etDetectedTitle);
        TextInputEditText etDetectedAmount = dialogView.findViewById(R.id.etDetectedAmount);
        TextInputEditText etDetectedDate = dialogView.findViewById(R.id.etDetectedDate);

        Calendar dialogCalendar = Calendar.getInstance();
        dialogCalendar.setTimeInMillis(payment.getDateMillis());
        normalizeCalendarToStartOfDay(dialogCalendar);

        tvDetectedSource.setText("Detected from " + payment.getSourceApp());
        tvDetectedPreview.setText(payment.getPreviewText());
        etDetectedTitle.setText(payment.getTitle());
        etDetectedAmount.setText(String.format(Locale.getDefault(), "%.2f", payment.getAmount()));
        etDetectedDate.setText(inputDateFormat.format(dialogCalendar.getTime()));
        etDetectedDate.setOnClickListener(v -> showDatePickerForField(dialogCalendar, etDetectedDate));

        String dialogTitle = pendingPayments.size() > 1
                ? String.format(Locale.getDefault(), "Payment Review (1 of %d)", pendingPayments.size())
                : "Payment Review";

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(dialogTitle)
                .setView(dialogView)
                .setCancelable(false)
                .setPositiveButton("Add", null)
                .setNegativeButton("Skip", null)
                .setNeutralButton("Later", null)
                .create();

        dialog.setOnShowListener(unused -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String title = etDetectedTitle.getText() == null
                        ? ""
                        : etDetectedTitle.getText().toString().trim();
                String amountText = etDetectedAmount.getText() == null
                        ? ""
                        : etDetectedAmount.getText().toString().trim();

                if (title.isEmpty()) {
                    title = "Online payment";
                }

                double amount;
                try {
                    amount = Double.parseDouble(amountText);
                } catch (NumberFormatException exception) {
                    Toast.makeText(this, "Enter a valid amount", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (amount <= 0d) {
                    Toast.makeText(this, "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                addExpenseEntry(title, amount, dialogCalendar.getTimeInMillis());
                PaymentDetectionStore.removeFirstPendingPayment(this);
                bindPaymentAlertsCard();
                dialog.dismiss();
                rvMonthlySummary.post(this::maybeShowNextDetectedPaymentDialog);
            });

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                PaymentDetectionStore.removeFirstPendingPayment(this);
                bindPaymentAlertsCard();
                dialog.dismiss();
                rvMonthlySummary.post(this::maybeShowNextDetectedPaymentDialog);
            });

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                bindPaymentAlertsCard();
                dialog.dismiss();
            });
        });

        dialog.setOnDismissListener(unused -> isPaymentReviewShowing = false);
        dialog.show();
    }

    private void addExpenseEntry(String title, double amount, long dateMillis) {
        expenseList.add(new Expense(title, amount, dateMillis));
        sortExpensesByDate();
        refreshDashboard();
    }

    private void showDatePickerForField(Calendar calendar, TextView targetView) {
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            calendar.set(Calendar.YEAR, y);
            calendar.set(Calendar.MONTH, m);
            calendar.set(Calendar.DAY_OF_MONTH, d);
            normalizeCalendarToStartOfDay(calendar);
            targetView.setText(inputDateFormat.format(calendar.getTime()));
        }, year, month, day);

        dialog.show();
    }

    private boolean isNotificationAccessEnabled() {
        String enabledListeners = Settings.Secure.getString(
                getContentResolver(),
                "enabled_notification_listeners"
        );

        if (enabledListeners == null || enabledListeners.isEmpty()) {
            return false;
        }

        String expectedComponent = new ComponentName(this, PaymentNotificationListenerService.class)
                .flattenToString();
        return enabledListeners.contains(expectedComponent);
    }

    private void openMonthExpenses(MonthSummary summary) {
        Intent intent = new Intent(this, ExpensesActivity.class);
        intent.putExtra(ExpensesActivity.EXTRA_MONTH_KEY, summary.getSortKey());
        intent.putExtra(ExpensesActivity.EXTRA_MONTH_LABEL, summary.getLabel());
        expensesLauncher.launch(intent);
    }
}
