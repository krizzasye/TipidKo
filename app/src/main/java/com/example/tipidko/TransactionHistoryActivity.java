package com.example.tipidko;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class TransactionHistoryActivity extends AppCompatActivity {

    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;
    private List<TextView> categoryButtons;
    private List<Button> timeButtons;
    private TextView tvDateRange;

    private TextView tvTotalSpent, tvTransactions;
    private String activePeriod = "Today";
    private String activeCategory = "All";
    private List<Expense> allExpenses = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            Intent intent = new Intent(TransactionHistoryActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        // UI setup
        tvTotalSpent = findViewById(R.id.tvTotalSpent);
        tvTransactions = findViewById(R.id.tvTransactions);
        tvDateRange = findViewById(R.id.tvDateRange);

        setupNavigation();
        setupFilters();
        loadExpenses();
        updateDisplay();
    }

    private void setupNavigation() {
        navHome = findViewById(R.id.navHome);
        navAdd = findViewById(R.id.navAdd);
        navBudget = findViewById(R.id.navBudget);
        navGoal = findViewById(R.id.navGoal);
        navHistory = findViewById(R.id.navHistory);
        navAI = findViewById(R.id.navAI);

        navHome.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        navAdd.setOnClickListener(v -> startActivity(new Intent(this, AddExpenseActivity.class)));
        navBudget.setOnClickListener(v -> startActivity(new Intent(this, AllowanceSetupActivity.class)));
        navGoal.setOnClickListener(v -> startActivity(new Intent(this, SavingsGoalsActivity.class)));
        navAI.setOnClickListener(v -> startActivity(new Intent(this, AiInsightsActivity.class)));
    }

    private void setupFilters() {
        // Category Buttons
        TextView tvAll = findViewById(R.id.tvAll);
        TextView tvFood = findViewById(R.id.tvFood);
        TextView tvTransport = findViewById(R.id.tvTransport);
        TextView tvSupplies = findViewById(R.id.tvSupplies);
        TextView tvSavings = findViewById(R.id.tvSavings);
        TextView tvOthers = findViewById(R.id.tvOthers);

        categoryButtons = Arrays.asList(tvAll, tvFood, tvTransport, tvSupplies, tvSavings, tvOthers);

        for (TextView button : categoryButtons) {
            button.setOnClickListener(v -> {
                setActiveCategory((TextView) v);
                activeCategory = ((TextView) v).getText().toString();
                updateDisplay();
            });
        }

        // Time Buttons
        Button btnToday = findViewById(R.id.btnToday);
        Button btnWeek = findViewById(R.id.btnWeek);
        Button btnMonth = findViewById(R.id.btnMonth);

        timeButtons = Arrays.asList(btnToday, btnWeek, btnMonth);

        for (Button button : timeButtons) {
            button.setOnClickListener(v -> {
                setActiveTimeButton((Button) v);
                activePeriod = ((Button) v).getText().toString();
                updateDisplay();
            });
        }

        setActiveTimeButton(btnToday);
    }

    private void loadExpenses() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences("AllowancePrefs_" + userId, MODE_PRIVATE);

        String json = prefs.getString("transactions", "[]");

        Gson gson = new Gson();
        Type type = new TypeToken<ArrayList<Expense>>(){}.getType();
        allExpenses = gson.fromJson(json, type);

        if (allExpenses == null) allExpenses = new ArrayList<>();
    }

    private void updateDisplay() {
        List<Expense> filtered = filterExpenses();
        float total = 0f;

        for (Expense e : filtered) total += e.getAmount();

        tvTotalSpent.setText("₱" + String.format(Locale.getDefault(), "%.2f", total));
        tvTransactions.setText(String.valueOf(filtered.size()));

        // Update header date
        updateDateRange();

// ✅ Update transaction header text based on selected time period
        TextView tvTransactionHeader = findViewById(R.id.tvTransactionHeader);

        switch (activePeriod) {
            case "Today":
                tvTransactionHeader.setText("Today's expenses");
                break;
            case "Week":
                tvTransactionHeader.setText("This week's expenses");
                break;
            case "Month":
                tvTransactionHeader.setText("This month's expenses");
                break;
        }


        // Layout references
        LinearLayout emptyStateLayout = findViewById(R.id.emptyStateLayout);
        LinearLayout expenseListContainer = findViewById(R.id.expenseListContainer);
        LinearLayout layoutCategoryBreakdown = findViewById(R.id.layoutCategoryBreakdown);
        LinearLayout breakdownContainer = findViewById(R.id.breakdownContainer);

        if (filtered.isEmpty()) {
            emptyStateLayout.setVisibility(View.VISIBLE);
            expenseListContainer.setVisibility(View.GONE);
            layoutCategoryBreakdown.setVisibility(View.GONE);
            return;
        }

        emptyStateLayout.setVisibility(View.GONE);
        expenseListContainer.setVisibility(View.VISIBLE);
        layoutCategoryBreakdown.setVisibility(View.VISIBLE);

        // Category breakdown
        breakdownContainer.removeAllViews();
        Map<String, Double> totals = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        double overall = 0.0;

        for (Expense e : filtered) {
            overall += e.getAmount();
            totals.put(e.getCategory(), totals.getOrDefault(e.getCategory(), 0.0) + e.getAmount());
            counts.put(e.getCategory(), counts.getOrDefault(e.getCategory(), 0) + 1);
        }

        LayoutInflater inflater = LayoutInflater.from(this);

        for (String category : totals.keySet()) {
            double catTotal = totals.get(category);
            int count = counts.get(category);
            double percent = (catTotal / overall) * 100;

            View itemView = inflater.inflate(R.layout.item_category_breakdown, breakdownContainer, false);
            ImageView ivIcon = itemView.findViewById(R.id.ivCategoryIcon);
            TextView tvCategory = itemView.findViewById(R.id.tvCategory);
            TextView tvTransactionCount = itemView.findViewById(R.id.tvTransactionCount);
            TextView tvAmount = itemView.findViewById(R.id.tvAmount);
            TextView tvPercentage = itemView.findViewById(R.id.tvPercentage);

            tvCategory.setText(category);
            tvTransactionCount.setText(count + (count == 1 ? " transaction" : " transactions"));
            tvAmount.setText("₱" + String.format(Locale.getDefault(), "%.2f", catTotal));
            tvPercentage.setText(String.format(Locale.getDefault(), "%.1f%%", percent));

            switch (category.toLowerCase()) {
                case "food": ivIcon.setImageResource(R.drawable.ic_food); break;
                case "transport": ivIcon.setImageResource(R.drawable.ic_transport); break;
                case "supplies": ivIcon.setImageResource(R.drawable.ic_supplies); break;
                case "savings": ivIcon.setImageResource(R.drawable.ic_savings); break;
                default: ivIcon.setImageResource(R.drawable.ic_others); break;
            }

            breakdownContainer.addView(itemView);
        }

        // Populate transaction list
        populateTransactionList(filtered);
    }

    private void updateDateRange() {
        Calendar now = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        String displayText = "Viewing: ";

        switch (activePeriod) {
            case "Today":
                displayText += sdf.format(now.getTime());
                break;
            case "Week":
                Calendar weekStart = (Calendar) now.clone();
                weekStart.add(Calendar.DAY_OF_YEAR, -6);
                displayText += sdf.format(weekStart.getTime()) + " - " + sdf.format(now.getTime());
                break;
            case "Month":
                Calendar monthStart = (Calendar) now.clone();
                monthStart.set(Calendar.DAY_OF_MONTH, 1);
                displayText += sdf.format(monthStart.getTime()) + " - " + sdf.format(now.getTime());
                break;
        }

        tvDateRange.setText(displayText);
    }

    private void populateTransactionList(List<Expense> filtered) {
        LinearLayout expenseListContainer = findViewById(R.id.expenseListContainer);
        expenseListContainer.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault());

        for (Expense e : filtered) {
            View itemView = inflater.inflate(R.layout.item_transaction, expenseListContainer, false);

            ImageView ivIcon = itemView.findViewById(R.id.ivCategoryIcon);
            TextView tvCategory = itemView.findViewById(R.id.tvCategory);
            TextView tvNote = itemView.findViewById(R.id.tvNote);
            TextView tvAmount = itemView.findViewById(R.id.tvAmount);
            TextView tvDate = itemView.findViewById(R.id.tvDate);

            tvCategory.setText(e.getCategory());
            tvAmount.setText("₱" + String.format(Locale.getDefault(), "%.2f", e.getAmount()));
            tvNote.setText(e.getNote().isEmpty() ? "" : e.getNote());
            tvDate.setText(sdf.format(new Date(e.getTimestamp())));

            switch (e.getCategory().toLowerCase()) {
                case "food": ivIcon.setImageResource(R.drawable.ic_food); break;
                case "transport": ivIcon.setImageResource(R.drawable.ic_transport); break;
                case "supplies": ivIcon.setImageResource(R.drawable.ic_supplies); break;
                case "savings": ivIcon.setImageResource(R.drawable.ic_savings); break;
                default: ivIcon.setImageResource(R.drawable.ic_others); break;
            }

            expenseListContainer.addView(itemView);
        }
    }

    private List<Expense> filterExpenses() {
        List<Expense> result = new ArrayList<>();
        long now = System.currentTimeMillis();

        for (Expense e : allExpenses) {
            long diffDays = TimeUnit.MILLISECONDS.toDays(now - e.getTimestamp());
            boolean matchPeriod = switch (activePeriod) {
                case "Today" -> isSameDay(e.getTimestamp(), now);
                case "Week" -> diffDays < 7;
                case "Month" -> diffDays < 30;
                default -> false;
            };

            boolean matchCategory = activeCategory.equals("All") || e.getCategory().equalsIgnoreCase(activeCategory);
            if (matchPeriod && matchCategory) result.add(e);
        }

        result.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
        return result;
    }

    private boolean isSameDay(long time1, long time2) {
        Calendar c1 = Calendar.getInstance();
        Calendar c2 = Calendar.getInstance();
        c1.setTimeInMillis(time1);
        c2.setTimeInMillis(time2);
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR)
                && c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    private void setActiveCategory(TextView selected) {
        for (TextView button : categoryButtons) {
            if (button == selected) {
                button.setBackgroundResource(R.drawable.rounded_pink_button);
                button.setTextColor(ContextCompat.getColor(this, android.R.color.white));
                button.setTypeface(null, Typeface.BOLD);
            } else {
                button.setBackgroundResource(R.drawable.rounded_white_button);
                button.setTextColor(Color.parseColor("#333333"));
                button.setTypeface(null, Typeface.NORMAL);
            }
        }
    }

    private void setActiveTimeButton(Button selected) {
        for (Button button : timeButtons) {
            if (button == selected) {
                button.setBackgroundColor(Color.parseColor("#FFE1F1"));
                button.setTextColor(Color.parseColor("#E91E63"));
                button.setTypeface(null, Typeface.BOLD);
            } else {
                button.setBackgroundColor(Color.parseColor("#F4F4F4"));
                button.setTextColor(Color.parseColor("#555555"));
                button.setTypeface(null, Typeface.NORMAL);
            }
        }
    }
}
