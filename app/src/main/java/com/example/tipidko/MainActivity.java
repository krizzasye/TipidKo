package com.example.tipidko;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import android.view.MotionEvent;


public class MainActivity extends AppCompatActivity {


    private TextView greetingText, subGreetingText, textCurrentBalance, textTotalAllowanceInfo;
    private ProgressBar progressBar;
    private TextView textTotalSpent, textTransactionCount;

    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;

    private LinearLayout btnAddExpense, btnSetBudget, btnSavingsGoal, btnViewHistory;


    private static final String PREFS_NAME = "AllowancePrefs";

    private FirebaseAuth mAuth;

    private double allowanceAmount = 0;
    private double spentToday = 0;
    private String allowanceType = "daily";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Initialize views

        greetingText = findViewById(R.id.greetingText);
        subGreetingText = findViewById(R.id.subGreetingText);
        textCurrentBalance = findViewById(R.id.textSpentTodayAmount);
        textTotalAllowanceInfo = findViewById(R.id.textTotalAllowanceInfo);
        progressBar = findViewById(R.id.progressBar);

        textTotalSpent = findViewById(R.id.textTotalSpentToday);
        textTransactionCount = findViewById(R.id.textTransactionCount);
        btnAddExpense = findViewById(R.id.btnAddExpense);
        btnSetBudget = findViewById(R.id.btnSetBudget);
        btnSavingsGoal = findViewById(R.id.btnSavingsGoal);
        btnViewHistory = findViewById(R.id.btnViewHistory);

        // Bottom navigation
        navHome = findViewById(R.id.navHome);
        navAdd = findViewById(R.id.navAdd);
        navBudget = findViewById(R.id.navBudget);
        navGoal = findViewById(R.id.navGoal);
        navHistory = findViewById(R.id.navHistory);
        navAI = findViewById(R.id.navAI);

        addPressAnimation(findViewById(R.id.btnAddExpense));
        addPressAnimation(findViewById(R.id.btnSetBudget));
        addPressAnimation(findViewById(R.id.btnSavingsGoal));
        addPressAnimation(findViewById(R.id.btnViewHistory));



        btnAddExpense.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddExpenseActivity.class))
        );

        btnSetBudget.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AllowanceSetupActivity.class))
        );

        btnSavingsGoal.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SavingsGoalsActivity.class))
        );

        btnViewHistory.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, TransactionHistoryActivity.class))
        );
        findViewById(R.id.btnViewAISuggestions).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AiInsightsActivity.class))
        );


        // Bottom nav clicks
        navHome.setOnClickListener(v -> {});
        navAdd.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddExpenseActivity.class))
        );
        navBudget.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AllowanceSetupActivity.class))
        );
        navGoal.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SavingsGoalsActivity.class))
        );
        navHistory.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, TransactionHistoryActivity.class))
        );
        navAI.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AiInsightsActivity.class))
        );

        findViewById(R.id.btnProfile).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ProfileActivity.class))
        );


        // Load data and update UI
        updateGreeting();
        checkAndResetAllowanceSummary();
        loadAllowanceSettings();
        loadTodaySummary();
    }
    private void addPressAnimation(View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.97f)
                            .scaleY(0.97f)
                            .setDuration(50)
                            .start();
                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(50)
                            .start();
                    break;
            }
            return false;
        });
    }



    /** 🟢 Greeting logic */
    private void updateGreeting() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor prefsEditor = prefs.edit();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        String displayName = currentUser.getDisplayName();

        if (!TextUtils.isEmpty(displayName)) {
            greetingText.setText("Hello, " + displayName + " 👋");
            prefsEditor.putString("name", displayName);
            prefsEditor.apply();
        } else {
            FirebaseFirestore db = FirebaseFirestore.getInstance();
            db.collection("users").document(currentUser.getUid())
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.contains("fullName")) {
                            String fullName = doc.getString("fullName");
                            greetingText.setText("Hello, " + fullName + " 👋");
                            prefsEditor.putString("name", fullName);
                            prefsEditor.apply();
                        } else {
                            String nameFallback = prefs.getString("name", "Saver");
                            greetingText.setText("Hello, " + nameFallback + " 👋");
                        }
                    })
                    .addOnFailureListener(e -> {
                        String nameFallback = prefs.getString("name", "Saver");
                        greetingText.setText("Hello, " + nameFallback + " 👋");
                    });
        }
    }

    // 🧹 Reset allowance summary if day/week/month changed
    private void checkAndResetAllowanceSummary() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);

        SharedPreferences.Editor editor = prefs.edit();

        // Get frequency: daily / weekly / monthly
        String mode = prefs.getString("allowanceMode", "daily");

        // Last reset period
        String lastReset = prefs.getString("lastAllowancePeriod", "");

        // Current period based on mode
        String currentPeriod = getCurrentPeriod(mode);

        // Reset only if period changed
        boolean shouldReset = !currentPeriod.equals(lastReset);

        if (shouldReset) {
            float allowance = prefs.getFloat("allowance", 0);
            float spent = prefs.getFloat("spentToday", 0);

            float remaining = Math.max(allowance - spent, 0);

            // store leftover
            editor.putFloat("remainingFromLastDay", remaining);

            // set today’s allowance to leftover
            editor.putFloat("allowance", remaining);

            // reset daily counters
            editor.putFloat("spentToday", 0);
            editor.putInt("transactionsToday", 0);
            editor.putFloat("spentFood", 0);
            editor.putFloat("spentTransport", 0);
            editor.putFloat("spentSupplies", 0);
            editor.putFloat("spentSavings", 0);
            editor.putFloat("spentOthers", 0);

            // update saved period
            editor.putString("lastAllowancePeriod", currentPeriod);

            editor.apply();

            // Show leftover dialog only if leftover > 0
            if (remaining > 0) {
                showSaveRemainingDialog(remaining);
            }
        }
    }

    private void loadAllowanceSettings() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);

        allowanceAmount = prefs.getFloat("allowance", 0);
        spentToday = prefs.getFloat("spentToday", 0);
        allowanceType = prefs.getString("frequency", "daily");

        TextView textStatus = findViewById(R.id.textStatus);

        double remaining = Math.max(allowanceAmount - spentToday, 0);
        textCurrentBalance.setText("₱" + String.format("%.2f", remaining));
        textTotalAllowanceInfo.setText("of ₱" + String.format("%.2f", allowanceAmount)
                + " " + allowanceType.toLowerCase() + " allowance");

        if (allowanceAmount > 0) {
            int progressPercent = (int) ((spentToday / allowanceAmount) * 100);
            progressBar.setProgress(progressPercent);

            if (progressPercent < 40) {
                textStatus.setText("Good");
                textStatus.setBackgroundResource(R.drawable.status_good_bg);
            } else if (progressPercent < 75) {
                textStatus.setText("Moderate");
                textStatus.setBackgroundResource(R.drawable.status_moderate_bg);
            } else {
                textStatus.setText("Low");
                textStatus.setBackgroundResource(R.drawable.status_low_bg);
            }
        } else {
            progressBar.setProgress(0);
            textStatus.setText("No Data");
            textStatus.setBackgroundResource(R.drawable.status_default_bg);
        }

        // ✅ NEW — Low Balance Warning behavior
        LinearLayout lowBalanceCard = findViewById(R.id.lowBalanceWarning);
        if (lowBalanceCard != null) {
            if (allowanceAmount > 0 && remaining <= allowanceAmount * 0.25) {
                lowBalanceCard.setVisibility(View.VISIBLE);
            } else {
                lowBalanceCard.setVisibility(View.GONE);
            }
        }
    }

    private void loadTodaySummary() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);

        float spentFood = prefs.getFloat("spentFood", 0);
        float spentTransport = prefs.getFloat("spentTransport", 0);
        float spentSupplies = prefs.getFloat("spentSupplies", 0);
        float spentSavings = prefs.getFloat("spentSavings", 0);
        float spentOthers = prefs.getFloat("spentOthers", 0);

        float totalSpentToday = prefs.getFloat("spentToday", 0);
        int transactionsToday = prefs.getInt("transactionsToday", 0);

        if (textTotalSpent != null)
            textTotalSpent.setText("₱" + String.format("%.2f", totalSpentToday));
        if (textTransactionCount != null)
            textTransactionCount.setText(String.valueOf(transactionsToday));

        LinearLayout recentSection = findViewById(R.id.recentExpensesSection);
        if (recentSection != null) {
            if (totalSpentToday == 0 && transactionsToday == 0) {
                recentSection.setVisibility(View.GONE);
            } else {
                recentSection.setVisibility(View.VISIBLE);

                TextView tvFood = findViewById(R.id.textRecentFood);
                TextView tvTransport = findViewById(R.id.textRecentTransport);
                TextView tvSupplies = findViewById(R.id.textRecentSupplies);
                TextView tvSavings = findViewById(R.id.textRecentSavings);
                TextView tvOthers = findViewById(R.id.textRecentOthers);

                LinearLayout foodLayout = findViewById(R.id.foodLayout);
                LinearLayout transportLayout = findViewById(R.id.transportLayout);
                LinearLayout suppliesLayout = findViewById(R.id.suppliesLayout);
                LinearLayout savingsLayout = findViewById(R.id.savingsLayout);
                LinearLayout othersLayout = findViewById(R.id.othersLayout);

                if (spentFood > 0) {
                    foodLayout.setVisibility(View.VISIBLE);
                    tvFood.setText("₱" + String.format("%.2f", spentFood));
                } else foodLayout.setVisibility(View.GONE);

                if (spentTransport > 0) {
                    transportLayout.setVisibility(View.VISIBLE);
                    tvTransport.setText("₱" + String.format("%.2f", spentTransport));
                } else transportLayout.setVisibility(View.GONE);

                if (spentSupplies > 0) {
                    suppliesLayout.setVisibility(View.VISIBLE);
                    tvSupplies.setText("₱" + String.format("%.2f", spentSupplies));
                } else suppliesLayout.setVisibility(View.GONE);

                if (spentSavings > 0) {
                    savingsLayout.setVisibility(View.VISIBLE);
                    tvSavings.setText("₱" + String.format("%.2f", spentSavings));
                } else savingsLayout.setVisibility(View.GONE);

                if (spentOthers > 0) {
                    othersLayout.setVisibility(View.VISIBLE);
                    tvOthers.setText("₱" + String.format("%.2f", spentOthers));
                } else othersLayout.setVisibility(View.GONE);
            }
        }
    }

    /** Reset current balance to zero and refresh UI */
    private void resetCurrentBalance() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);

        SharedPreferences.Editor editor = prefs.edit();

        // Reset EVERYTHING for new day
        editor.putFloat("allowance", 0);   // <<<<< IMPORTANT FIX
        editor.putFloat("spentToday", 0);
        editor.putFloat("remainingFromLastDay", 0);
        editor.putInt("transactionsToday", 0);

        editor.putFloat("spentFood", 0);
        editor.putFloat("spentTransport", 0);
        editor.putFloat("spentSupplies", 0);
        editor.putFloat("spentSavings", 0);
        editor.putFloat("spentOthers", 0);

        editor.apply();

        loadAllowanceSettings();
        loadTodaySummary();
    }
    private String getCurrentPeriod(String mode) {
        SimpleDateFormat formatter;

        switch (mode.toLowerCase()) {
            case "weekly":
                formatter = new SimpleDateFormat("yyyy-ww", Locale.getDefault());
                break;
            case "monthly":
                formatter = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
                break;
            default:
                formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                break;
        }

        return formatter.format(new Date());
    }


    private void showSaveRemainingDialog(float remaining) {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_save_remaining);
        dialog.setCancelable(true);

        TextView tvMessage = dialog.findViewById(R.id.tvMessage);
        Spinner spinner = dialog.findViewById(R.id.spinnerGoalList);
        Button btnAdd = dialog.findViewById(R.id.btnAddToSavings);
        Button btnSkip = dialog.findViewById(R.id.btnSkip);

        tvMessage.setText("You still have ₱" + String.format("%.2f", remaining) +
                " left. Do you want to add it to your savings goal?");

        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        SharedPreferences prefs = getSharedPreferences("SavingsPrefs_" + userId, MODE_PRIVATE);

        String json = prefs.getString("GOALS_JSON", "[]");

        java.util.List<String> activeGoals = new java.util.ArrayList<>();

        try {
            org.json.JSONArray arr = new org.json.JSONArray(json);

            // 👉 FIXED FILTER: exclude completed + expired goals
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
            long today = System.currentTimeMillis();

            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject goal = arr.getJSONObject(i);

                double target = goal.optDouble("target", 0);
                double saved = goal.optDouble("saved", 0);
                String deadline = goal.optString("deadline", "");

                boolean isCompleted = saved >= target && target > 0;
                boolean isExpired = false;

                if (!deadline.isEmpty()) {
                    try {
                        Date d = sdf.parse(deadline);
                        if (d != null && d.getTime() < today && saved < target) {
                            isExpired = true;
                        }
                    } catch (Exception ignored) {}
                }

                // Only active valid goals
                if (!isCompleted && !isExpired) {
                    activeGoals.add(goal.optString("title", "Goal " + (i + 1)));
                }
            }

            // If none are valid
            if (activeGoals.isEmpty()) {
                activeGoals.add("No active goals available");
                btnAdd.setEnabled(false);
            }

            // Apply the spinner
            android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                    this,
                    android.R.layout.simple_spinner_item,
                    activeGoals
            );
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);

        } catch (org.json.JSONException e) {
            e.printStackTrace();
        }

        // ADD TO SAVINGS
        btnAdd.setOnClickListener(v -> {
            String selectedGoal = spinner.getSelectedItem().toString();

            if (selectedGoal.equals("No active goals available")) {
                Toast.makeText(this, "No goals to add savings to.", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                org.json.JSONArray arr = new org.json.JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject goal = arr.getJSONObject(i);
                    if (goal.optString("title").equals(selectedGoal)) {
                        if (goal.optString("title").equals(selectedGoal)) {

                            // 1️⃣ UPDATE SAVED AMOUNT
                            goal.put("saved", goal.optDouble("saved", 0) + remaining);

                            // 2️⃣ ADD LEFTOVER LOG ENTRY
                            JSONArray logs = goal.optJSONArray("logs");
                            if (logs == null) logs = new JSONArray();

                            JSONObject logItem = new JSONObject();
                            logItem.put("date", new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(new Date()));
                            logItem.put("amount", remaining);
                            logItem.put("type", "leftover");

                            logs.put(logItem);
                            goal.put("logs", logs);

                            break;
                        }

                        break;
                    }
                }

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("GOALS_JSON", arr.toString());
                editor.apply();

                resetCurrentBalance(); // Reset for new day

                Toast.makeText(this,
                        "₱" + remaining + " added to \"" + selectedGoal + "\" 🎯",
                        Toast.LENGTH_SHORT).show();

                dialog.dismiss();

            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        // SKIP SAVING
        btnSkip.setOnClickListener(v -> {
            resetCurrentBalance();
            Toast.makeText(this, "You skipped saving the remaining balance.", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        checkAndResetAllowanceSummary();
        loadAllowanceSettings();
        loadTodaySummary();
    }
}
