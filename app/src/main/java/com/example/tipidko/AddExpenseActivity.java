package com.example.tipidko;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;


import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

public class AddExpenseActivity extends AppCompatActivity {

    class CategoryBudgetItem {
        String name;
        float totalBudget;
        float remainingBudget;
        int iconResId;

        CategoryBudgetItem(String name, float totalBudget, float remainingBudget, int iconResId) {
            this.name = name;
            this.totalBudget = totalBudget;
            this.remainingBudget = remainingBudget;
            this.iconResId = iconResId;
        }

        @Override
        public String toString() {
            // This is what spinnerCategory.getSelectedItem().toString() will return
            return name;
        }
    }

    class CategoryBudgetAdapter extends ArrayAdapter<CategoryBudgetItem> {

        public CategoryBudgetAdapter(Context context, List<CategoryBudgetItem> list) {
            super(context, 0, list);
        }

        // Selected spinner view
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext())
                        .inflate(R.layout.spinner_category_selected, parent, false);
            }

            CategoryBudgetItem item = getItem(position);

            ImageView icon = convertView.findViewById(R.id.imgSelectedIcon);
            TextView tvSelected = convertView.findViewById(R.id.tvSelectedCategory);

            if (item != null) {
                icon.setImageResource(item.iconResId);
                tvSelected.setText(item.name);
            }

            return convertView;
        }

        // Dropdown rows
        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext())
                        .inflate(R.layout.spinner_category_item, parent, false);
            }

            CategoryBudgetItem item = getItem(position);

            ImageView icon = convertView.findViewById(R.id.imgCategoryIcon);
            TextView tvName = convertView.findViewById(R.id.tvCategoryName);
            TextView tvRemaining = convertView.findViewById(R.id.tvCategoryRemaining);
            LinearLayout layoutRemaining = convertView.findViewById(R.id.layoutRemaining);

            if (item != null) {
                icon.setImageResource(item.iconResId);
                tvName.setText(item.name);

                // ⭐ Hide remaining if user is NOT using auto-distribution
                if (item.totalBudget == 0 && item.remainingBudget == 0) {
                    layoutRemaining.setVisibility(View.GONE);
                } else {
                    layoutRemaining.setVisibility(View.VISIBLE);
                    tvRemaining.setText("₱" + (int) item.remainingBudget +
                            " / ₱" + (int) item.totalBudget + " remaining");
                }
            }

            return convertView;
        }

    }
    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;
    private EditText inputAmount, inputNote;
    private Spinner spinnerCategory;
    private Button btn10, btn20, btn50, btn100, btn150, btn200, btnAddExpense;

    // ✅ For preview card
    private LinearLayout expensePreviewCard;
    private TextView tvPreviewCategory, tvPreviewAmount, tvPreviewNote;
    private ImageView ivPreviewIcon; // Added for category icon

    private static final String PREFS_NAME = "AllowancePrefs";
    private String selectedSavingsGoal = null;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        // 🔙 Back button (top right)
        findViewById(R.id.btnBack).setOnClickListener(v -> {
            Intent intent = new Intent(AddExpenseActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        // ✅ Initialize bottom navigation icons
        navHome = findViewById(R.id.navHome);
        navAdd = findViewById(R.id.navAdd);
        navBudget = findViewById(R.id.navBudget);
        navGoal = findViewById(R.id.navGoal);
        navHistory = findViewById(R.id.navHistory);
        navAI = findViewById(R.id.navAI);

        // ✅ Initialize input, spinner, and buttons
        inputAmount = findViewById(R.id.inputAmount);
        inputNote = findViewById(R.id.inputNote);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btn10 = findViewById(R.id.btn10);
        btn20 = findViewById(R.id.btn20);
        btn50 = findViewById(R.id.btn50);
        btn100 = findViewById(R.id.btn100);
        btn150 = findViewById(R.id.btn150);
        btn200 = findViewById(R.id.btn200);
        btnAddExpense = findViewById(R.id.btnAddExpense);

        String[] categoriesFromXML = getResources().getStringArray(R.array.category_items);

        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        SharedPreferences prefs = getSharedPreferences("AllowancePrefs_" + userId, MODE_PRIVATE);


// Total budgets (from AllowanceSetupActivity)
        float foodTotal = prefs.getFloat("food", 0);
        float transportTotal = prefs.getFloat("transport", 0);
        float suppliesTotal = prefs.getFloat("school", 0);
        float savingsTotal = prefs.getFloat("savings", 0);
        float othersTotal = prefs.getFloat("others", 0);

// Spent amounts (from AddExpenseActivity tracking)
        float spentFood = prefs.getFloat("spentFood", 0);
        float spentTransport = prefs.getFloat("spentTransport", 0);
        float spentSupplies = prefs.getFloat("spentSupplies", 0);
        float spentSavings = prefs.getFloat("spentSavings", 0);
        float spentOthers = prefs.getFloat("spentOthers", 0);

// Build list for spinner with remaining + icons
        List<CategoryBudgetItem> list = new ArrayList<>();

        for (String cat : categoriesFromXML) {
            switch (cat) {
                case "Food":
                    list.add(new CategoryBudgetItem(
                            cat,
                            foodTotal,
                            Math.max(0, foodTotal - spentFood),
                            R.drawable.ic_food
                    ));
                    break;

                case "Transport":
                    list.add(new CategoryBudgetItem(
                            cat,
                            transportTotal,
                            Math.max(0, transportTotal - spentTransport),
                            R.drawable.ic_transport
                    ));
                    break;

                case "Supplies":
                    list.add(new CategoryBudgetItem(
                            cat,
                            suppliesTotal,
                            Math.max(0, suppliesTotal - spentSupplies),
                            R.drawable.ic_supplies
                    ));
                    break;

                case "Savings":
                    list.add(new CategoryBudgetItem(
                            cat,
                            savingsTotal,
                            Math.max(0, savingsTotal - spentSavings),
                            R.drawable.ic_savings
                    ));
                    break;

                case "Others":
                default:
                    list.add(new CategoryBudgetItem(
                            cat,
                            othersTotal,
                            Math.max(0, othersTotal - spentOthers),
                            R.drawable.ic_others
                    ));
                    break;
            }

        }

        CategoryBudgetAdapter adapter = new CategoryBudgetAdapter(this, list);
        spinnerCategory.setAdapter(adapter);


        // ✅ Initialize preview card (make sure these IDs exist in XML)
        expensePreviewCard = findViewById(R.id.expensePreviewCard);
        tvPreviewCategory = findViewById(R.id.tvPreviewCategory);
        tvPreviewAmount = findViewById(R.id.tvPreviewAmount);
        tvPreviewNote = findViewById(R.id.tvPreviewNote);
        ivPreviewIcon = findViewById(R.id.imgPreviewIcon);

        // Hide preview card by default
        expensePreviewCard.setVisibility(View.GONE);

        // ✅ Quick amount button listeners
        btn10.setOnClickListener(v -> setAmount(10));
        btn20.setOnClickListener(v -> setAmount(20));
        btn50.setOnClickListener(v -> setAmount(50));
        btn100.setOnClickListener(v -> setAmount(100));
        btn150.setOnClickListener(v -> setAmount(150));
        btn200.setOnClickListener(v -> setAmount(200));

        // ✅ Note text listener to show preview card
        inputNote.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String note = s.toString().trim();
                String category = spinnerCategory.getSelectedItem() != null
                        ? spinnerCategory.getSelectedItem().toString()
                        : "";
                String amount = inputAmount.getText().toString().trim();

                if (!note.isEmpty()) {
                    expensePreviewCard.setVisibility(View.VISIBLE);
                    tvPreviewCategory.setText(category.isEmpty() ? "Food" : category);
                    tvPreviewAmount.setText("₱" + (amount.isEmpty() ? "0.00" : amount));
                    tvPreviewNote.setText(note);
                    updatePreviewIcon(category); // ✅ Update icon here
                } else {
                    expensePreviewCard.setVisibility(View.GONE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {

                String category = parent.getItemAtPosition(position).toString();

                // 🟢 If user chooses "Savings", show goal selector dialog
                if (category.equals("Savings")) {
                    showSavingsGoalSelector();
                }

                updatePreviewIcon(category);

                if (expensePreviewCard.getVisibility() == View.VISIBLE) {
                    tvPreviewCategory.setText(category);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });


        // ✅ Add Expense button
        btnAddExpense.setOnClickListener(v -> addExpense());

        // ✅ Bottom navigation click listeners
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(AddExpenseActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        navAdd.setOnClickListener(v -> {});

        navBudget.setOnClickListener(v -> {
            startActivity(new Intent(AddExpenseActivity.this, AllowanceSetupActivity.class));
            finish();
        });

        navGoal.setOnClickListener(v -> {
            startActivity(new Intent(AddExpenseActivity.this, SavingsGoalsActivity.class));
            finish();
        });

        navHistory.setOnClickListener(v -> {
            startActivity(new Intent(AddExpenseActivity.this, TransactionHistoryActivity.class));
            finish();
        });

        navAI.setOnClickListener(v -> {
            startActivity(new Intent(AddExpenseActivity.this, AiInsightsActivity.class));
            finish();
        });
    }

    // ✅ Helper method to update input field
    private void setAmount(int amount) {
        inputAmount.setText(String.valueOf(amount));
    }

    // ✅ Updates the icon based on the selected category
    private void updatePreviewIcon(String category) {
        if (ivPreviewIcon == null) return;

        switch (category) {
            case "Food":
                ivPreviewIcon.setImageResource(R.drawable.ic_food);
                break;
            case "Transport":
                ivPreviewIcon.setImageResource(R.drawable.ic_transport);
                break;
            case "Supplies":
                ivPreviewIcon.setImageResource(R.drawable.ic_supplies);
                break;
            case "Savings":
                ivPreviewIcon.setImageResource(R.drawable.ic_savings);
                break;
            default:
                ivPreviewIcon.setImageResource(R.drawable.ic_others);
                break;
        }
    }

    // ✅ Add expense and save to SharedPreferences
    private void addExpense() {
        String amountStr = inputAmount.getText().toString().trim();
        String noteStr = inputNote.getText().toString().trim();

        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Enter an amount!", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);
        String category = spinnerCategory.getSelectedItem().toString();
        // ⭐ Auto-insert goal name into history when Savings is selected
        if (category.equals("Savings") && selectedSavingsGoal != null) {
            noteStr = "Added to goal: " + selectedSavingsGoal;
        }


        if (category.equals("Savings") && selectedSavingsGoal != null) {
            addMoneyToGoal(selectedSavingsGoal, amount);
        }


        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);


        SharedPreferences.Editor editor = prefs.edit();

        float spentToday = prefs.getFloat("spentToday", 0);
        spentToday += amount;
        editor.putFloat("spentToday", spentToday);

        int transactionsToday = prefs.getInt("transactionsToday", 0);
        transactionsToday += 1;
        editor.putInt("transactionsToday", transactionsToday);

        float spentFood = prefs.getFloat("spentFood", 0);
        float spentTransport = prefs.getFloat("spentTransport", 0);
        float spentSupplies = prefs.getFloat("spentSupplies", 0);
        float spentSavings = prefs.getFloat("spentSavings", 0);
        float spentOthers = prefs.getFloat("spentOthers", 0);

        switch (category) {
            case "Food":
                spentFood += amount;
                editor.putFloat("spentFood", spentFood);
                break;
            case "Transport":
                spentTransport += amount;
                editor.putFloat("spentTransport", spentTransport);
                break;
            case "Supplies":
                spentSupplies += amount;
                editor.putFloat("spentSupplies", spentSupplies);
                break;
            case "Savings":
                spentSavings += amount;
                editor.putFloat("spentSavings", spentSavings);
                break;
            default:
                spentOthers += amount;
                editor.putFloat("spentOthers", spentOthers);
                break;
        }

// ✅ Save expense details for Transaction History
        Gson gson = new Gson();
        String json = prefs.getString("transactions", "[]");
        Type type = new TypeToken<List<Expense>>() {}.getType();
        List<Expense> transactions = gson.fromJson(json, type);
        if (transactions == null) transactions = new ArrayList<>();

        Expense newExpense = new Expense(
                java.util.UUID.randomUUID().toString(), // unique ID
                category,
                (float) amount,
                noteStr,
                System.currentTimeMillis()
        );

        transactions.add(0, newExpense); // Add newest first

        String updatedJson = gson.toJson(transactions);
        editor.putString("transactions", updatedJson);

        editor.apply();
// ✅ Save individual expense to SharedPreferences
        SharedPreferences expPrefs = getSharedPreferences("ExpensesData_" + userId, MODE_PRIVATE);
        SharedPreferences.Editor expEditor = expPrefs.edit();

        String existingData = expPrefs.getString("expenses", "");
        String newRecord = category + "|" + amount + "|" + noteStr + "|" + System.currentTimeMillis() + ";";

        expEditor.putString("expenses", existingData + newRecord);
        expEditor.apply();

        Toast.makeText(this, " Expense added!" + (noteStr.isEmpty() ? "" : "\nNote: " + noteStr), Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
    private void showSavingsGoalSelector() {
        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        SharedPreferences prefs = getSharedPreferences("SavingsPrefs_" + userId, MODE_PRIVATE);


        String json = prefs.getString("GOALS_JSON", "[]");

        try {
            JSONArray goals = new JSONArray(json);
            List<String> activeGoals = new ArrayList<>();

            for (int i = 0; i < goals.length(); i++) {
                JSONObject g = goals.getJSONObject(i);
                double target = g.optDouble("target", 0);
                double saved = g.optDouble("saved", 0);
                String deadline = g.optString("deadline", "");

                long daysLeft = calculateDaysLeft(deadline);

                boolean isCompleted = saved >= target && target > 0;
                boolean isExpired = daysLeft == 0 && saved < target;

                if (!isCompleted && !isExpired) {
                    activeGoals.add(g.optString("title"));
                }
            }

            if (activeGoals.isEmpty()) {
                Toast.makeText(this, "No active savings goals!", Toast.LENGTH_SHORT).show();
                return;
            }

            // open your existing dialog
            Dialog dialog = new Dialog(this);
            dialog.setContentView(R.layout.dialog_select_goal);

            Spinner spinner = dialog.findViewById(R.id.spinnerGoalList);
            Button btnSelect = dialog.findViewById(R.id.btnConfirmAdd);

            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, activeGoals);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);

            btnSelect.setOnClickListener(v -> {
                String selectedGoal = spinner.getSelectedItem().toString();

                // ✔ Update preview so the user knows which goal is selected
                tvPreviewCategory.setText("Savings → " + selectedGoal);

                // ✔ Store selected goal for addExpense() later
                selectedSavingsGoal = selectedGoal;

                dialog.dismiss();
            });

            dialog.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    private long calculateDaysLeft(String deadlineStr) {
        if (deadlineStr == null || deadlineStr.isEmpty()) return 0;

        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM/dd/yyyy");
            java.util.Date deadline = sdf.parse(deadlineStr);
            long diff = deadline.getTime() - System.currentTimeMillis();
            return Math.max(diff / (1000L * 60 * 60 * 24), 0);
        } catch (Exception e) {
            return 0;
        }
    }
    private void addMoneyToGoal(String goalName, double amount) {
        try {
            String userId = "guest";
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
            }
            SharedPreferences prefs = getSharedPreferences("SavingsPrefs_" + userId, MODE_PRIVATE);


            String json = prefs.getString("GOALS_JSON", "[]");
            JSONArray arr = new JSONArray(json);

            for (int i = 0; i < arr.length(); i++) {
                JSONObject goal = arr.getJSONObject(i);

                if (goal.optString("title").equals(goalName)) {

                    double saved = goal.optDouble("saved", 0);
                    double target = goal.optDouble("target", 0);

                    double newSaved = Math.min(saved + amount, target);
                    goal.put("saved", newSaved);

                    arr.put(i, goal);
                    break;
                }
            }

            prefs.edit().putString("GOALS_JSON", arr.toString()).apply();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }



}
