package com.example.expensetracker;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;

public class ExpensesActivity extends AppCompatActivity {

    public static final String EXTRA_MONTH_KEY = "extra_month_key";
    public static final String EXTRA_MONTH_LABEL = "extra_month_label";

    RecyclerView recyclerViewExpenses;
    ExpenseAdapter adapter;
    ArrayList<Expense> allExpenses;
    ArrayList<Expense> visibleExpenses;
    boolean dataChanged;
    MaterialButton btnThemeExpenses;
    TextView tvExpenseCount, tvExpensesTitle, tvEmptyState;
    View cardExpensesHeader, contentExpenses;
    View orbExpensesTop, orbExpensesBottom;
    int selectedMonthKey;
    String selectedMonthLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        ThemePreferenceManager.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expenses);

        recyclerViewExpenses = findViewById(R.id.recyclerViewExpenses);
        MaterialButton btnBack = findViewById(R.id.btnBack);
        btnThemeExpenses = findViewById(R.id.btnThemeExpenses);
        tvExpenseCount = findViewById(R.id.tvExpenseCount);
        tvExpensesTitle = findViewById(R.id.tvExpensesTitle);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        cardExpensesHeader = findViewById(R.id.cardExpensesHeader);
        contentExpenses = findViewById(R.id.contentExpenses);
        orbExpensesTop = findViewById(R.id.orbExpensesTop);
        orbExpensesBottom = findViewById(R.id.orbExpensesBottom);
        selectedMonthKey = getIntent().getIntExtra(EXTRA_MONTH_KEY, -1);
        selectedMonthLabel = getIntent().getStringExtra(EXTRA_MONTH_LABEL);

        allExpenses = loadDataFromPrefs();
        normalizeLegacyDates();
        visibleExpenses = buildVisibleExpenses(allExpenses);
        sortExpensesByDate(visibleExpenses);

        adapter = new ExpenseAdapter(this, visibleExpenses, this::onExpenseDeleted);
        recyclerViewExpenses.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewExpenses.setAdapter(adapter);
        recyclerViewExpenses.scheduleLayoutAnimation();

        btnBack.setOnClickListener(v -> finish());
        bindThemeButton();
        updateHeader();
        updateExpenseCount();
        updateEmptyState();
        startSceneMotion();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ArrayList<Expense> latest = loadDataFromPrefs();
        allExpenses.clear();
        allExpenses.addAll(latest);
        normalizeLegacyDates();
        visibleExpenses.clear();
        visibleExpenses.addAll(buildVisibleExpenses(allExpenses));
        sortExpensesByDate(visibleExpenses);
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        bindThemeButton();
        updateHeader();
        updateExpenseCount();
        updateEmptyState();
    }

    private void onExpenseDeleted(Expense deletedExpense) {
        allExpenses.remove(deletedExpense);
        dataChanged = true;
        saveData();
        updateHeader();
        updateExpenseCount();
        updateEmptyState();
    }

    @Override
    public void finish() {
        if (dataChanged) {
            setResult(RESULT_OK);
        }
        super.finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (dataChanged) {
            saveData();
        }
    }

    private void saveData() {

        SharedPreferences prefs = getSharedPreferences("expense_data", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        Gson gson = new Gson();

        String json = gson.toJson(allExpenses);

        editor.putString("expense_list", json);
        editor.apply();
    }

    private ArrayList<Expense> loadDataFromPrefs() {

        SharedPreferences prefs = getSharedPreferences("expense_data", MODE_PRIVATE);

        Gson gson = new Gson();

        String json = prefs.getString("expense_list", null);

        Type type = new TypeToken<ArrayList<Expense>>(){}.getType();

        ArrayList<Expense> loaded = gson.fromJson(json, type);

        if (loaded == null) {
            loaded = new ArrayList<>();
        }
        return loaded;
    }

    private void sortExpensesByDate(ArrayList<Expense> expenses) {
        Collections.sort(expenses, (a, b) -> Long.compare(b.getDateMillis(), a.getDateMillis()));
    }

    private void normalizeLegacyDates() {
        long todayMillis = getTodayStartMillis();
        for (Expense expense : allExpenses) {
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

    private void normalizeCalendarToStartOfDay(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private void bindThemeButton() {
        btnThemeExpenses.setText(ThemePreferenceManager.getToggleLabel(this));
        btnThemeExpenses.setOnClickListener(v -> {
            if (dataChanged) {
                saveData();
            }
            ThemePreferenceManager.toggleTheme(this);
            recreate();
        });
    }

    private void updateExpenseCount() {
        int count = visibleExpenses.size();
        String label = count == 1 ? "1 item in this month" : count + " items in this month";
        tvExpenseCount.setText(label);
    }

    private void updateHeader() {
        if (selectedMonthKey == -1 || selectedMonthLabel == null || selectedMonthLabel.isEmpty()) {
            tvExpensesTitle.setText("Expense History");
        } else {
            tvExpensesTitle.setText(selectedMonthLabel);
        }
    }

    private void updateEmptyState() {
        boolean isEmpty = visibleExpenses.isEmpty();
        recyclerViewExpenses.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private void startSceneMotion() {
        UiEffects.startFloating(orbExpensesTop, 9200L, 14f, 18f);
        UiEffects.startFloating(orbExpensesBottom, 10400L, 16f, 20f);
        UiEffects.animateEntrance(cardExpensesHeader, 0L, 28f);
        UiEffects.animateEntrance(contentExpenses, 130L, 30f);
    }

    private ArrayList<Expense> buildVisibleExpenses(ArrayList<Expense> sourceExpenses) {
        ArrayList<Expense> filteredExpenses = new ArrayList<>();
        for (Expense expense : sourceExpenses) {
            if (selectedMonthKey == -1 || getMonthKey(expense.getDateMillis()) == selectedMonthKey) {
                filteredExpenses.add(expense);
            }
        }
        return filteredExpenses;
    }

    private int getMonthKey(long dateMillis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(dateMillis);
        return calendar.get(Calendar.YEAR) * 100 + calendar.get(Calendar.MONTH);
    }
}
