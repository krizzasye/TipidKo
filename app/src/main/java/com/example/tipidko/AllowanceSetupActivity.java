package com.example.tipidko;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import android.app.AlertDialog;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class AllowanceSetupActivity extends AppCompatActivity {

    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;
    private Spinner frequencySpinner;
    private LinearLayout autoDistributeButton;
    private Button smartDistributeButton, btnSaveSettings;

    // Inputs
    private EditText allowanceInput, foodInput, transportInput, schoolInput, savingsInput, othersInput;
    // Displays
    private TextView totalAllocatedText, allowanceAmountText, remainingText;

    private double allowanceAmount = 0;
    private double totalAllocated = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_allowance_setup);

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            Intent intent = new Intent(AllowanceSetupActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        // Frequency Spinner
        frequencySpinner = findViewById(R.id.frequency_spinner);
        String[] frequencyOptions = {"Daily", "Weekly", "Monthly"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                frequencyOptions
        );
        frequencySpinner.setAdapter(adapter);

        // Initialize fields
        allowanceInput = findViewById(R.id.allowance_amount);
        foodInput = findViewById(R.id.food_amount);
        transportInput = findViewById(R.id.transport_amount);
        schoolInput = findViewById(R.id.school_supplies_amount);
        savingsInput = findViewById(R.id.savings_amount);
        othersInput = findViewById(R.id.others_amount);

        autoDistributeButton = findViewById(R.id.auto_distribute_btn);
        smartDistributeButton = findViewById(R.id.smart_distribute_btn);
        btnSaveSettings = findViewById(R.id.btnSaveSettings);

        totalAllocatedText = findViewById(R.id.tvTotalAllocated);
        allowanceAmountText = findViewById(R.id.tv_allowance_amount);
        remainingText = findViewById(R.id.tv_remaining);

        // Load saved settings
        loadSettings();

        // Watch for changes in all fields
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateTotals();
            }
            @Override public void afterTextChanged(Editable s) { }
        };

        allowanceInput.addTextChangedListener(watcher);
        foodInput.addTextChangedListener(watcher);
        transportInput.addTextChangedListener(watcher);
        schoolInput.addTextChangedListener(watcher);
        savingsInput.addTextChangedListener(watcher);
        othersInput.addTextChangedListener(watcher);

        // Auto Distribute
        autoDistributeButton.setOnClickListener(v -> applyFixedDistribution());

        // Smart AI Distribution
        smartDistributeButton.setOnClickListener(v -> applySmartDistribution());

        // Save Settings
        btnSaveSettings.setOnClickListener(v -> saveSettings());

        setupBottomNav();
    }

    // Fixed Auto Distribution
    private void applyFixedDistribution() {
        allowanceAmount = parseDouble(allowanceInput.getText().toString());
        if (allowanceAmount <= 0) {
            Toast.makeText(this, "Enter your total allowance first!", Toast.LENGTH_SHORT).show();
            return;
        }

        double food = allowanceAmount * 0.40;
        double transport = allowanceAmount * 0.20;
        double school = allowanceAmount * 0.15;
        double savings = allowanceAmount * 0.15;
        double others = allowanceAmount * 0.10;

        foodInput.setText(String.format(Locale.getDefault(), "%.2f", food));
        transportInput.setText(String.format(Locale.getDefault(), "%.2f", transport));
        schoolInput.setText(String.format(Locale.getDefault(), "%.2f", school));
        savingsInput.setText(String.format(Locale.getDefault(), "%.2f", savings));
        othersInput.setText(String.format(Locale.getDefault(), "%.2f", others));

        updateTotals();
    }

    // Smart AI Distribution (currently using sample data – you can later hook real history)
    private void applySmartDistribution() {
        allowanceAmount = parseDouble(allowanceInput.getText().toString());
        if (allowanceAmount <= 0) {
            Toast.makeText(this, "Enter your total allowance first!", Toast.LENGTH_SHORT).show();
            return;
        }

        // TODO: Replace with real past spending data from your transactions
        Map<String, Double> pastSpending = new HashMap<>();
        pastSpending.put("food", 520.0);
        pastSpending.put("transport", 180.0);
        pastSpending.put("school", 200.0);
        pastSpending.put("savings", 100.0);
        pastSpending.put("others", 50.0);

        double totalPast = 0;
        for (double val : pastSpending.values()) {
            totalPast += val;
        }

        if (totalPast == 0) {
            Toast.makeText(this, "No past spending data found. Using default ratios.", Toast.LENGTH_SHORT).show();
            applyFixedDistribution();
            return;
        }

        double foodRatio = pastSpending.get("food") / totalPast;
        double transportRatio = pastSpending.get("transport") / totalPast;
        double schoolRatio = pastSpending.get("school") / totalPast;
        double savingsRatio = pastSpending.get("savings") / totalPast;
        double othersRatio = pastSpending.get("others") / totalPast;

        foodInput.setText(String.format(Locale.getDefault(), "%.2f", allowanceAmount * foodRatio));
        transportInput.setText(String.format(Locale.getDefault(), "%.2f", allowanceAmount * transportRatio));
        schoolInput.setText(String.format(Locale.getDefault(), "%.2f", allowanceAmount * schoolRatio));
        savingsInput.setText(String.format(Locale.getDefault(), "%.2f", allowanceAmount * savingsRatio));
        othersInput.setText(String.format(Locale.getDefault(), "%.2f", allowanceAmount * othersRatio));

        updateTotals();
    }

    // Update totals
    private void updateTotals() {
        allowanceAmount = parseDouble(allowanceInput.getText().toString());

        double food = parseDouble(foodInput.getText().toString());
        double transport = parseDouble(transportInput.getText().toString());
        double school = parseDouble(schoolInput.getText().toString());
        double savings = parseDouble(savingsInput.getText().toString());
        double others = parseDouble(othersInput.getText().toString());

        totalAllocated = food + transport + school + savings + others;
        double remaining = allowanceAmount - totalAllocated;

        // If you prefer to clamp to zero:
        if (remaining < 0) remaining = 0;

        allowanceAmountText.setText("₱" + String.format(Locale.getDefault(), "%.2f", allowanceAmount));
        totalAllocatedText.setText("₱" + String.format(Locale.getDefault(), "%.2f", totalAllocated));
        remainingText.setText("₱" + String.format(Locale.getDefault(), "%.2f", remaining));
    }

    private double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) return 0;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // Save Settings (with daily/weekly/monthly check)
    private void saveSettings() {
        if (allowanceAlreadySetForCurrentPeriod()) {
            SharedPreferences prefs = getAllowancePrefs();
            String mode = prefs.getString("allowanceMode", "daily");

            String message;
            switch (mode) {
                case "weekly":
                    message = "You already set your allowance for this week!";
                    break;
                case "monthly":
                    message = "You already set your allowance for this month!";
                    break;
                default:
                    message = "You already set your allowance for today!";
                    break;
            }

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences prefs = getAllowancePrefs();
        float currentAllowance = prefs.getFloat("allowance", 0);
        float spent = prefs.getFloat("spentToday", 0);
        float remaining = currentAllowance - spent;

        // If no previous allowance was set, skip leftover dialog
        if (currentAllowance <= 0) {
            saveAllowancePrefs();

            // ⭐ FIX: Only mark if actual allowance has been set
            if (allowanceAmount > 0) {
                markAllowanceSetForCurrentPeriod();
            }
            return;
        }

        if (remaining > 0) {
            showSaveRemainingDialog(remaining, () -> {
                saveAllowancePrefs();

                // ⭐ FIX: Only mark if actual allowance has been set
                if (allowanceAmount > 0) {
                    markAllowanceSetForCurrentPeriod();
                }
            });
        } else {
            saveAllowancePrefs();

            // ⭐ FIX: Only mark if actual allowance has been set
            if (allowanceAmount > 0) {
                markAllowanceSetForCurrentPeriod();
            }
        }
    }

    private void saveAllowancePrefs() {
        SharedPreferences prefs = getAllowancePrefs();
        SharedPreferences.Editor editor = prefs.edit();

        editor.putFloat("allowance", (float) allowanceAmount);         // current working allowance
        editor.putFloat("baseAllowance", (float) allowanceAmount);     // original planned allowance
        editor.putFloat("food", (float) parseDouble(foodInput.getText().toString()));
        editor.putFloat("transport", (float) parseDouble(transportInput.getText().toString()));
        editor.putFloat("school", (float) parseDouble(schoolInput.getText().toString()));
        editor.putFloat("savings", (float) parseDouble(savingsInput.getText().toString()));
        editor.putFloat("others", (float) parseDouble(othersInput.getText().toString()));

        String frequencyText = frequencySpinner.getSelectedItem() != null
                ? frequencySpinner.getSelectedItem().toString()
                : "Daily";

        editor.putString("frequency", frequencyText);
        editor.putString("allowanceMode", frequencyText.toLowerCase(Locale.getDefault()));

        // Reset spentToday + categories for the new period
        editor.putFloat("spentToday", 0f);
        editor.putInt("transactionsToday", 0);
        editor.putFloat("spentFood", 0f);
        editor.putFloat("spentTransport", 0f);
        editor.putFloat("spentSupplies", 0f);
        editor.putFloat("spentSavings", 0f);
        editor.putFloat("spentOthers", 0f);

        editor.apply();

        Toast.makeText(this, "Settings saved!", Toast.LENGTH_SHORT).show();
        updateTotals();
    }

    // Load Settings
    private void loadSettings() {
        SharedPreferences prefs = getAllowancePrefs();
        boolean isNewPeriod = !allowanceAlreadySetForCurrentPeriod();

        if (isNewPeriod) {
            // New day/week/month → clear planner (your original behavior)
            allowanceInput.setText("");
            foodInput.setText("");
            transportInput.setText("");
            schoolInput.setText("");
            savingsInput.setText("");
            othersInput.setText("");
            return;
        }

        allowanceInput.setText(String.valueOf(prefs.getFloat("allowance", 0)));
        foodInput.setText(String.valueOf(prefs.getFloat("food", 0)));
        transportInput.setText(String.valueOf(prefs.getFloat("transport", 0)));
        schoolInput.setText(String.valueOf(prefs.getFloat("school", 0)));
        savingsInput.setText(String.valueOf(prefs.getFloat("savings", 0)));
        othersInput.setText(String.valueOf(prefs.getFloat("others", 0)));

        String frequency = prefs.getString("frequency", "Daily");
        ArrayAdapter<String> adapter = (ArrayAdapter<String>) frequencySpinner.getAdapter();
        if (adapter != null) {
            int position = adapter.getPosition(frequency);
            if (position >= 0) {
                frequencySpinner.setSelection(position);
            }
        }

        updateTotals();
    }

    private void showSaveRemainingDialog(float remaining, Runnable onFinished) {
        new AlertDialog.Builder(this)
                .setTitle("Remaining Balance")
                .setMessage("You still have ₱" + String.format(Locale.getDefault(), "%.2f", remaining) + " left. Do you want to add it to your savings goal?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    dialog.dismiss();
                    showSelectGoalDialog(remaining, onFinished);
                })
                .setNegativeButton("No, Skip", (dialog, which) -> {
                    dialog.dismiss();
                    Toast.makeText(this, "Skipped saving. Remaining balance will not carry over.", Toast.LENGTH_SHORT).show();
                    onFinished.run();
                })
                .show();
    }

    private void showSelectGoalDialog(float remaining, Runnable onFinished) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_select_goal, null);
        builder.setView(view);

        Spinner spinnerGoalList = view.findViewById(R.id.spinnerGoalList);
        Button btnConfirmAdd = view.findViewById(R.id.btnConfirmAdd);

        SharedPreferences prefs = getSavingsPrefs();
        String goalsJson = prefs.getString("GOALS_JSON", "[]");
        List<String> goalNames = new ArrayList<>();
        JSONArray goalsArray;

        try {
            goalsArray = new JSONArray(goalsJson);
            SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());
            long today = System.currentTimeMillis();

            for (int i = 0; i < goalsArray.length(); i++) {
                JSONObject goal = goalsArray.getJSONObject(i);

                double target = goal.optDouble("target", 0.0);
                double saved = goal.optDouble("saved", 0.0);
                String deadline = goal.optString("deadline", "");

                boolean isCompleted = saved >= target && target > 0;
                boolean isExpired = false;

                if (!deadline.isEmpty()) {
                    Date date = sdf.parse(deadline);
                    if (date != null && date.getTime() < today && saved < target) {
                        isExpired = true;
                    }
                }

                if (!isCompleted && !isExpired) {
                    goalNames.add(goal.optString("title", "Goal " + (i + 1)));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            goalsArray = new JSONArray();
        }

        if (goalNames.isEmpty()) {
            goalNames.add("No active goals available");
            btnConfirmAdd.setEnabled(false);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, goalNames);
        spinnerGoalList.setAdapter(adapter);

        AlertDialog dialog = builder.create();
        dialog.show();

        JSONArray finalGoalsArray = goalsArray;
        btnConfirmAdd.setOnClickListener(v -> {
            String selectedGoal = spinnerGoalList.getSelectedItem().toString();

            if (!"No active goals available".equals(selectedGoal)) {
                try {
                    for (int i = 0; i < finalGoalsArray.length(); i++) {
                        JSONObject goal = finalGoalsArray.getJSONObject(i);
                        if (goal.getString("title").equals(selectedGoal)) {
                            double newSaved = goal.optDouble("saved", 0) + remaining;
                            goal.put("saved", newSaved);

                            // Add leftover log
                            JSONArray logs = goal.optJSONArray("logs");
                            if (logs == null) logs = new JSONArray();

                            JSONObject logItem = new JSONObject();
                            logItem.put("date", new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(new Date()));
                            logItem.put("amount", remaining);
                            logItem.put("type", "leftover");
                            logs.put(logItem);

                            goal.put("logs", logs);

                            prefs.edit().putString("GOALS_JSON", finalGoalsArray.toString()).apply();

                            Toast.makeText(this, "Added ₱" + remaining + " to goal: " + selectedGoal, Toast.LENGTH_SHORT).show();
                            if (newSaved >= goal.optDouble("target", 0)) {
                                Toast.makeText(this, "Goal \"" + selectedGoal + "\" completed!", Toast.LENGTH_LONG).show();
                            }
                            break;
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            dialog.dismiss();
            onFinished.run();
        });
    }

    // Check if allowance for this period is already set
    private boolean allowanceAlreadySetForCurrentPeriod() {
        SharedPreferences prefs = getAllowancePrefs();

        float savedAllowance = prefs.getFloat("allowance", 0);
        if (savedAllowance <= 0) {
            return false; // First time OR reset → allow user to set allowance
        }

        String mode = prefs.getString("allowanceMode", "daily");
        String lastSetPeriod = prefs.getString("lastAllowancePeriod", "");

        String currentPeriod = getCurrentPeriod(mode);

        return currentPeriod.equals(lastSetPeriod);
    }

    // Save that the allowance is already set for this period
    private void markAllowanceSetForCurrentPeriod() {
        SharedPreferences prefs = getAllowancePrefs();
        SharedPreferences.Editor editor = prefs.edit();
        String mode = prefs.getString("allowanceMode", "daily"); // default to daily
        String currentPeriod = getCurrentPeriod(mode);
        editor.putString("lastAllowancePeriod", currentPeriod);
        editor.apply();
    }

    // Get current date/week/month depending on mode
    private String getCurrentPeriod(String mode) {
        SimpleDateFormat formatter;
        if (mode == null) mode = "daily";

        switch (mode.toLowerCase(Locale.getDefault())) {
            case "weekly":
                formatter = new SimpleDateFormat("yyyy-ww", Locale.getDefault()); // Year + week number
                break;
            case "monthly":
                formatter = new SimpleDateFormat("yyyy-MM", Locale.getDefault()); // Year + month
                break;
            default:
                formatter = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()); // Year + day
                break;
        }
        return formatter.format(new Date());
    }

    // Bottom Navigation
    private void setupBottomNav() {
        View bottomNav = findViewById(R.id.bottomNav);
        navHome = bottomNav.findViewById(R.id.navHome);
        navAdd = bottomNav.findViewById(R.id.navAdd);
        navBudget = bottomNav.findViewById(R.id.navBudget);
        navGoal = bottomNav.findViewById(R.id.navGoal);
        navHistory = bottomNav.findViewById(R.id.navHistory);
        navAI = bottomNav.findViewById(R.id.navAI);

        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(AllowanceSetupActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        navAdd.setOnClickListener(v ->
                startActivity(new Intent(AllowanceSetupActivity.this, AddExpenseActivity.class))
        );

        // Already here
        navBudget.setOnClickListener(v -> { });

        navGoal.setOnClickListener(v ->
                startActivity(new Intent(AllowanceSetupActivity.this, SavingsGoalsActivity.class))
        );

        navHistory.setOnClickListener(v ->
                startActivity(new Intent(AllowanceSetupActivity.this, TransactionHistoryActivity.class))
        );

        navAI.setOnClickListener(v ->
                startActivity(new Intent(AllowanceSetupActivity.this, AiInsightsActivity.class))
        );
    }

    // Helpers for userId and prefs
    private String getUserId() {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            return FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        return "guest";
    }

    private SharedPreferences getAllowancePrefs() {
        String userId = getUserId();
        return getSharedPreferences("AllowancePrefs_" + userId, MODE_PRIVATE);
    }

    private SharedPreferences getSavingsPrefs() {
        String userId = getUserId();
        return getSharedPreferences("SavingsPrefs_" + userId, MODE_PRIVATE);
    }
}
