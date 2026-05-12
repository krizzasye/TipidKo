package com.example.tipidko;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Switch;
import android.widget.CheckBox;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SavingsGoalsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "SavingsPrefs";
    private static final String GOALS_KEY = "GOALS_JSON";

    private LinearLayout layoutNoGoal, layoutAddMoney, goalsContainer;
    private Button btnCreateGoal;
    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;

    private SharedPreferences prefs;

    private DecimalFormat moneyFormat = new DecimalFormat("#,##0.00");
    private SimpleDateFormat sdf = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault());

    private LinearLayout layoutCompletedHeader, layoutCompletedGoals;
    private LinearLayout layoutExpiredHeader, layoutExpiredGoals;
    private TextView tvCompletedTitle, tvExpiredTitle;
    private ImageView ivCompletedToggle, ivExpiredToggle;

    private boolean isCompletedExpanded = false;
    private boolean isExpiredExpanded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_savings_goals);

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            Intent intent = new Intent(SavingsGoalsActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });


        String userId = "";
        try {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } catch (Exception e) {
            userId = "defaultUser"; // fallback
        }

        prefs = getSharedPreferences(PREFS_NAME + "_" + userId, Context.MODE_PRIVATE);


        layoutNoGoal = findViewById(R.id.layout_no_goal);
        layoutAddMoney = findViewById(R.id.layout_add_money);
        goalsContainer = findViewById(R.id.goalsContainer);
        btnCreateGoal = findViewById(R.id.btn_create_goal);

        navHome = findViewById(R.id.navHome);
        navAdd = findViewById(R.id.navAdd);
        navBudget = findViewById(R.id.navBudget);
        navGoal = findViewById(R.id.navGoal);
        navHistory = findViewById(R.id.navHistory);
        navAI = findViewById(R.id.navAI);

        layoutCompletedHeader = findViewById(R.id.layout_completed_header);
        layoutCompletedGoals = findViewById(R.id.layout_completed_goals);
        layoutExpiredHeader = findViewById(R.id.layout_expired_header);
        layoutExpiredGoals = findViewById(R.id.layout_expired_goals);
        tvCompletedTitle = findViewById(R.id.tv_completed_title);
        tvExpiredTitle = findViewById(R.id.tv_expired_title);
        ivCompletedToggle = findViewById(R.id.iv_completed_toggle);
        ivExpiredToggle = findViewById(R.id.iv_expired_toggle);

        layoutCompletedHeader.setOnClickListener(v -> {
            isCompletedExpanded = !isCompletedExpanded;
            layoutCompletedGoals.setVisibility(isCompletedExpanded ? View.VISIBLE : View.GONE);
            ivCompletedToggle.setRotation(isCompletedExpanded ? 180f : 0f);
        });

        layoutExpiredHeader.setOnClickListener(v -> {
            isExpiredExpanded = !isExpiredExpanded;
            layoutExpiredGoals.setVisibility(isExpiredExpanded ? View.VISIBLE : View.GONE);
            ivExpiredToggle.setRotation(isExpiredExpanded ? 180f : 0f);
        });

        refreshGoalsUI();

        btnCreateGoal.setOnClickListener(v -> openCreateGoalDialog());
        layoutAddMoney.setOnClickListener(v -> openAddMoneyDialog());

        navHome.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        navAdd.setOnClickListener(v -> {
            startActivity(new Intent(this, AddExpenseActivity.class));
            finish();
        });
        navBudget.setOnClickListener(v -> {
            startActivity(new Intent(this, AllowanceSetupActivity.class));
            finish();
        });
        navGoal.setOnClickListener(v -> {});
        navHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, TransactionHistoryActivity.class));
            finish();
        });
        navAI.setOnClickListener(v -> {
            startActivity(new Intent(this, AiInsightsActivity.class));
            finish();
        });

    }

    private JSONArray loadGoalsJsonArray() {
        String json = prefs.getString(GOALS_KEY, "[]");
        try {
            return new JSONArray(json);
        } catch (JSONException e) {
            e.printStackTrace();
            return new JSONArray();
        }
    }

    private void saveGoalsJsonArray(JSONArray array) {
        prefs.edit().putString(GOALS_KEY, array.toString()).apply();
    }

    private void refreshGoalsUI() {
        goalsContainer.removeAllViews();
        layoutCompletedGoals.removeAllViews();
        layoutExpiredGoals.removeAllViews();

        JSONArray goals = loadGoalsJsonArray();
        if (goals.length() == 0) {
            // No goals exist
            layoutNoGoal.setVisibility(View.VISIBLE);
            layoutAddMoney.setVisibility(View.GONE);
            layoutCompletedHeader.setVisibility(View.GONE);
            layoutCompletedGoals.setVisibility(View.GONE);
            layoutExpiredHeader.setVisibility(View.GONE);
            layoutExpiredGoals.setVisibility(View.GONE);
        } else {
            // At least one goal exists
            layoutNoGoal.setVisibility(View.GONE);
            layoutAddMoney.setVisibility(View.VISIBLE);

            List<JSONObject> completed = new ArrayList<>();
            List<JSONObject> expired = new ArrayList<>();
            List<JSONObject> active = new ArrayList<>();

            for (int i = 0; i < goals.length(); i++) {
                try {
                    JSONObject goal = goals.getJSONObject(i);
                    double target = goal.optDouble("target", 0.0);
                    double saved = goal.optDouble("saved", 0.0);
                    String deadline = goal.optString("deadline", "");
                    long daysLeft = calculateDaysLeft(deadline);

                    if (saved >= target && target > 0) {
                        completed.add(goal);
                    } else if (daysLeft == 0 && saved < target) {
                        expired.add(goal);
                    } else {
                        active.add(goal);
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            // Show completed and expired headers even if their count is 0
            layoutCompletedHeader.setVisibility(View.VISIBLE);
            layoutExpiredHeader.setVisibility(View.VISIBLE);
            layoutCompletedGoals.setVisibility(isCompletedExpanded && !completed.isEmpty() ? View.VISIBLE : View.GONE);
            layoutExpiredGoals.setVisibility(isExpiredExpanded && !expired.isEmpty() ? View.VISIBLE : View.GONE);

            tvCompletedTitle.setText("Completed Goals (" + completed.size() + ")");
            tvExpiredTitle.setText("Expired Goals (" + expired.size() + ")");

            // Add active goals
            for (JSONObject goal : active) addGoalCardToContainer(goal, -1);

            // Add completed goals
            for (JSONObject goal : completed) {
                View card = LayoutInflater.from(this).inflate(R.layout.item_goal_completed, layoutCompletedGoals, false);
                TextView tvGoalName = card.findViewById(R.id.tvGoalName);
                TextView tvProgressAmount = card.findViewById(R.id.tvProgressAmount);
                TextView tvDaysLeft = card.findViewById(R.id.tvDaysLeft);
                ProgressBar progressBar = card.findViewById(R.id.progressGoal);

                String title = goal.optString("title", "Goal");
                double target = goal.optDouble("target", 0.0);
                double saved = goal.optDouble("saved", 0.0);
                String deadline = goal.optString("deadline", "");

                tvGoalName.setText(title);
                tvProgressAmount.setText("₱" + moneyFormat.format(saved) + " / ₱" + moneyFormat.format(target));
                tvDaysLeft.setText("Completed on " + (deadline.isEmpty() ? "—" : deadline));
                progressBar.setProgress(100);

                ImageView btnDeleteGoal = card.findViewById(R.id.btnDeleteGoal);
                if (btnDeleteGoal != null)
                    btnDeleteGoal.setOnClickListener(v -> showDeleteGoalDialog(goal));

                layoutCompletedGoals.addView(card);
            }

            // Add expired goals
            for (JSONObject goal : expired) {
                View card = LayoutInflater.from(this).inflate(R.layout.item_goal_expired, layoutExpiredGoals, false);
                TextView tvGoalName = card.findViewById(R.id.tvGoalName);
                TextView tvProgressAmount = card.findViewById(R.id.tvProgressAmount);
                TextView tvDaysLeft = card.findViewById(R.id.tvDaysLeft);
                ProgressBar progressBar = card.findViewById(R.id.progressGoal);
                TextView tvPercent = card.findViewById(R.id.tvPercent);

                String title = goal.optString("title", "Goal");
                double target = goal.optDouble("target", 0.0);
                double saved = goal.optDouble("saved", 0.0);
                String deadline = goal.optString("deadline", "");

                int percent = target <= 0 ? 0 : (int) Math.round((saved / target) * 100.0);
                percent = Math.max(0, Math.min(percent, 100));

                tvGoalName.setText(title);
                tvProgressAmount.setText("₱" + moneyFormat.format(saved) + " / ₱" + moneyFormat.format(target));
                tvPercent.setText(percent + "% reached before deadline");
                tvDaysLeft.setText("Expired on " + (deadline.isEmpty() ? "—" : deadline));
                progressBar.setProgress(percent);

                ImageView btnDeleteGoal = card.findViewById(R.id.btnDeleteGoal);
                btnDeleteGoal.setOnClickListener(v -> showDeleteGoalDialog(goal));
                layoutExpiredGoals.addView(card);
            }
        }
    }

    private void addGoalCardToContainer(JSONObject goal, int index) {
        try {
            View card = LayoutInflater.from(this).inflate(R.layout.item_goal_card, goalsContainer, false);
            TextView tvGoalName = card.findViewById(R.id.tvGoalName);
            TextView tvGoalTarget = card.findViewById(R.id.tvGoalTarget);
            TextView tvProgressAmount = card.findViewById(R.id.tvProgressAmount);
            TextView tvPercent = card.findViewById(R.id.tvPercent);
            TextView tvDaysLeft = card.findViewById(R.id.tvDaysLeft);
            TextView tvDailyTarget = card.findViewById(R.id.tvDailyTarget);
            ProgressBar progressBar = card.findViewById(R.id.progressGoal);

            String title = goal.optString("title", "Goal");
            double target = goal.optDouble("target", 0.0);
            double saved = goal.optDouble("saved", 0.0);
            String deadline = goal.optString("deadline", "");

            tvGoalName.setText(title);
            tvGoalTarget.setText("Target: ₱" + moneyFormat.format(target) + (deadline.isEmpty() ? "" : " by " + deadline));
            tvProgressAmount.setText("₱" + moneyFormat.format(saved) + " / ₱" + moneyFormat.format(target));

            int percent = target <= 0 ? 0 : (int) Math.round((saved / target) * 100.0);
            percent = Math.max(0, Math.min(percent, 100));
            tvPercent.setText(percent + "% completed");
            progressBar.setProgress(percent);

            long daysLeft = calculateDaysLeft(deadline);
            tvDaysLeft.setText(daysLeft + " days left");

            double remaining = Math.max(target - saved, 0.0);
            double daily = daysLeft <= 0 ? remaining : (remaining / daysLeft);
            tvDailyTarget.setText(remaining <= 0 ? "Goal reached" : "₱" + moneyFormat.format(daily) + " per day to reach your goal");

            ImageView btnDeleteGoal = card.findViewById(R.id.btnDeleteGoal);
            if (btnDeleteGoal != null)
                btnDeleteGoal.setOnClickListener(v -> showDeleteGoalDialog(goal));

// -------------- Load Savings Logs (Sorted + Styled + Scrollable) --------------
            LinearLayout layoutLog = card.findViewById(R.id.layoutSavingsLog);
            LinearLayout logContainer = card.findViewById(R.id.logContainer);

// Clear previous logs to avoid duplication
            logContainer.removeAllViews();

            JSONArray logs = goal.optJSONArray("logs");

            if (logs != null && logs.length() > 0) {

                // Show the activity section
                layoutLog.setVisibility(View.VISIBLE);

                // 1️⃣ Convert JSONArray → List for sorting
                List<JSONObject> logList = new ArrayList<>();
                for (int i = 0; i < logs.length(); i++) {
                    logList.add(logs.getJSONObject(i));
                }

                // 2️⃣ Sort newest → oldest
                Collections.sort(logList, (a, b) -> {
                    String da = a.optString("date", "");
                    String db = b.optString("date", "");

                    try {
                        Date d1 = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).parse(da);
                        Date d2 = new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).parse(db);
                        return d2.compareTo(d1);  // newest first
                    } catch (Exception e) {
                        return 0;
                    }
                });

                // 3️⃣ Add logs to UI (with type labels)
                for (JSONObject entry : logList) {
                    String date = entry.optString("date", "");
                    double amount = entry.optDouble("amount", 0);
                    String type = entry.optString("type", "");

                    String label = "Added ₱" + moneyFormat.format(amount);

                    if (type.equals("leftover")) label += " from leftover";
                    else if (type.equals("manual")) label += " manually";

                    TextView tv = new TextView(this);
                    tv.setText("• " + date + " — " + label);
                    tv.setTextSize(12);
                    tv.setPadding(0, 4, 0, 4);
                    tv.setTextColor(0xFF444444);

                    logContainer.addView(tv);
                }

            } else {
                layoutLog.setVisibility(View.GONE);
            }

// 4️⃣ Limit max height and allow scroll
            layoutLog.getLayoutParams().height = LinearLayout.LayoutParams.WRAP_CONTENT;
            layoutLog.post(() -> {
                int maxHeight = (int) (150 * getResources().getDisplayMetrics().density); // 150dp

                if (layoutLog.getHeight() > maxHeight) {
                    layoutLog.getLayoutParams().height = maxHeight;
                    layoutLog.setPadding(8, 8, 8, 8);

                    // Wrap the logContainer inside a ScrollView
                    ScrollView sv = new ScrollView(this);
                    sv.addView(logContainer);
                    layoutLog.removeAllViews();
                    layoutLog.addView(sv);

                    sv.setVerticalScrollBarEnabled(true);
                }
            });

            goalsContainer.addView(card);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openCreateGoalDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_create_goal);
        dialog.setCancelable(true);

        EditText etGoalTitle = dialog.findViewById(R.id.etGoalTitle);
        EditText etTargetAmount = dialog.findViewById(R.id.etTargetAmount);
        EditText etDeadline = dialog.findViewById(R.id.etDeadline);
        etDeadline.setOnClickListener(v -> {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePicker = new DatePickerDialog(
                    SavingsGoalsActivity.this,
                    (view, selectedYear, selectedMonth, selectedDay) -> {

                        String formatted = String.format(Locale.getDefault(),
                                "%02d/%02d/%04d",
                                selectedMonth + 1, selectedDay, selectedYear);

                        etDeadline.setText(formatted);
                    },
                    year, month, day
            );

            datePicker.show();
        });

        ImageView btnClose = dialog.findViewById(R.id.btnClose);
        Button btnCreate = dialog.findViewById(R.id.btnCreateGoal);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCreate.setOnClickListener(v -> {
            String title = etGoalTitle.getText().toString().trim();
            String amountStr = etTargetAmount.getText().toString().trim();
            String deadlineStr = etDeadline.getText().toString().trim();

            if (TextUtils.isEmpty(title)) {
                etGoalTitle.setError("Enter a goal name");
                return;
            }
            if (TextUtils.isEmpty(amountStr)) {
                etTargetAmount.setError("Enter target amount");
                return;
            }

            double target;
            try {
                target = Double.parseDouble(amountStr);
                if (target <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                etTargetAmount.setError("Invalid number");
                return;
            }

            if (!deadlineStr.isEmpty()) {
                try {
                    sdf.setLenient(false);
                    if (sdf.parse(deadlineStr) == null)
                        throw new ParseException(deadlineStr, 0);
                } catch (ParseException e) {
                    etDeadline.setError("Invalid date (MM/dd/yyyy)");
                    return;
                }
            }

            JSONObject newGoal = new JSONObject();
            try {
                newGoal.put("title", title);
                newGoal.put("target", target);
                newGoal.put("saved", 0.0);
                newGoal.put("deadline", deadlineStr);
                JSONArray arr = loadGoalsJsonArray();
                arr.put(newGoal);
                saveGoalsJsonArray(arr);
            } catch (JSONException e) {
                e.printStackTrace();
            }

            refreshGoalsUI();
            dialog.dismiss();
            Toast.makeText(this, "Goal created", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    private void openAddMoneyDialog() {
        openAddMoneyDialogForIndex(-1);
    }

    private void openAddMoneyDialogForIndex(int indexToPreselect) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_add_money);
        dialog.setCancelable(true);

        Spinner spinner = dialog.findViewById(R.id.spinnerGoalList);
        EditText etAmount = dialog.findViewById(R.id.etAmountToAdd);
        ImageView btnClose = dialog.findViewById(R.id.btnCloseAddMoney);
        Button btnAdd = dialog.findViewById(R.id.btnAddMoney);
        Switch switchDeduct = dialog.findViewById(R.id.switchDeductAllowance);
        CheckBox checkConfirm = dialog.findViewById(R.id.checkDeductConfirm);
        TextView tvExplanation = dialog.findViewById(R.id.tvDeductExplanation);

        JSONArray arr = loadGoalsJsonArray();

        // 🔥 ONLY ACTIVE GOALS
        List<String> names = new ArrayList<>();
        List<Integer> activeIndexes = new ArrayList<>();

        for (int i = 0; i < arr.length(); i++) {
            JSONObject goal = arr.optJSONObject(i);

            double target = goal.optDouble("target", 0.0);
            double saved = goal.optDouble("saved", 0.0);
            String deadline = goal.optString("deadline", "");
            long daysLeft = calculateDaysLeft(deadline);

            boolean isCompleted = saved >= target && target > 0;
            boolean isExpired = daysLeft == 0 && saved < target;

            if (!isCompleted && !isExpired) {
                names.add(goal.optString("title", "Goal " + (i + 1)));
                activeIndexes.add(i);
            }
        }

        // If no active goals exist
        if (names.isEmpty()) {
            Toast.makeText(this, "No active goals to add money to.", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            return;
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        if (indexToPreselect >= 0 && indexToPreselect < names.size())
            spinner.setSelection(indexToPreselect);

        switchDeduct.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                checkConfirm.setChecked(true);
                tvExplanation.setText("Yes - This will create a savings expense and reduce your current balance.");
            } else {
                checkConfirm.setChecked(false);
                tvExplanation.setText("❌ No - This will only update your goal progress (visual tracker only).");
            }
        });

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnAdd.setOnClickListener(v -> {
            String sAmount = etAmount.getText().toString().trim();
            if (TextUtils.isEmpty(sAmount)) {
                etAmount.setError("Enter amount");
                return;
            }

            double add;
            try {
                add = Double.parseDouble(sAmount);
                if (add <= 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                etAmount.setError("Invalid number");
                return;
            }

            // 🔥 IMPORTANT: Map spinner index → actual goal index
            int selectedIndex = activeIndexes.get(spinner.getSelectedItemPosition());
            boolean deductFromAllowance = switchDeduct.isChecked();

            if (deductFromAllowance) {
                String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                SharedPreferences allowancePrefs = getSharedPreferences("AllowancePrefs_" + userId, MODE_PRIVATE);
                SharedPreferences.Editor editor = allowancePrefs.edit();

                float spentToday = allowancePrefs.getFloat("spentToday", 0);
                int transactionsToday = allowancePrefs.getInt("transactionsToday", 0);
                float spentSavings = allowancePrefs.getFloat("spentSavings", 0);

                spentToday += (float) add;
                transactionsToday += 1;
                spentSavings += (float) add;

                editor.putFloat("spentToday", spentToday);
                editor.putInt("transactionsToday", transactionsToday);
                editor.putFloat("spentSavings", spentSavings);
                editor.apply();

// Transaction record
                try {
                    String json = allowancePrefs.getString("transactions", "[]");
                    JSONArray transactions = new JSONArray(json);

                    JSONObject newTx = new JSONObject();
                    newTx.put("category", "Savings");
                    newTx.put("amount", add);
                    newTx.put("note", "Added to goal: " + spinner.getSelectedItem().toString());
                    newTx.put("timestamp", System.currentTimeMillis());

                    transactions.put(newTx);
                    allowancePrefs.edit().putString("transactions", transactions.toString()).apply();
                } catch (Exception e) {
                    e.printStackTrace();
                }


                updateGoalSavedAmount(selectedIndex, add);

                Toast.makeText(this,
                        "₱" + moneyFormat.format(add) +
                                " added to goal and deducted from allowance.",
                        Toast.LENGTH_SHORT).show();
            } else {
                updateGoalSavedAmount(selectedIndex, add);
                Toast.makeText(this,
                        "₱" + moneyFormat.format(add) +
                                " added to goal (no deduction).",
                        Toast.LENGTH_SHORT).show();
            }

            dialog.dismiss();
        });

        dialog.show();
    }


    private void updateGoalSavedAmount(int goalIndex, double addAmount) {
        try {
            JSONArray arr = loadGoalsJsonArray();
            if (goalIndex < 0 || goalIndex >= arr.length()) {
                Toast.makeText(this, "Invalid goal selected", Toast.LENGTH_SHORT).show();
                return;
            }

            JSONObject goal = arr.getJSONObject(goalIndex);

            // ---- 1️⃣ Add savings log entry ----
            JSONArray logs = goal.optJSONArray("logs");
            if (logs == null) logs = new JSONArray();

            JSONObject logItem = new JSONObject();
            logItem.put("date", new SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(new Date()));
            logItem.put("amount", addAmount);
            logItem.put("type", "manual");  // left-over logs added later in MainActivity

            logs.put(logItem);
            goal.put("logs", logs);


            // ---- 2️⃣ Update saved amount ----
            double saved = goal.optDouble("saved", 0.0);
            double target = goal.optDouble("target", 0.0);
            double newSaved = Math.min(saved + addAmount, target);
            goal.put("saved", newSaved);

            arr.put(goalIndex, goal);
            saveGoalsJsonArray(arr);

            refreshGoalsUI();

            Toast.makeText(this, "Added ₱" + moneyFormat.format(addAmount) + " to " + goal.optString("title"), Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
        }
    }


    private void showDeleteGoalDialog(JSONObject goalToDelete) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_delete_goal);
        dialog.setCancelable(true);

        TextView tvDialogTitle = dialog.findViewById(R.id.tvDialogTitle);
        TextView tvDialogMessage = dialog.findViewById(R.id.tvDialogMessage);
        Button btnDelete = dialog.findViewById(R.id.btnDelete);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);

        String goalName = goalToDelete.optString("title", "this goal");
        tvDialogMessage.setText("Are you sure you want to delete \"" + goalName + "\"? This action cannot be undone.");

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnDelete.setOnClickListener(v -> {
            try {
                JSONArray arr = loadGoalsJsonArray();
                JSONArray updated = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject g = arr.getJSONObject(i);
                    // skip the one being deleted
                    if (!g.optString("title", "").equals(goalToDelete.optString("title", ""))) {
                        updated.put(g);
                    }
                }
                saveGoalsJsonArray(updated);
                refreshGoalsUI();
                Toast.makeText(this, "Goal deleted", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            } catch (JSONException e) {
                e.printStackTrace();
            }
        });

        dialog.show();
    }

    // ---------- Utility ----------
    private long calculateDaysLeft(String deadlineStr) {
        if (TextUtils.isEmpty(deadlineStr)) return 0;
        try {
            Date deadline = sdf.parse(deadlineStr);
            long diff = deadline.getTime() - System.currentTimeMillis();
            return Math.max(diff / (1000L * 60 * 60 * 24), 0);
        } catch (ParseException e) {
            return 0;
        }
    }
}
