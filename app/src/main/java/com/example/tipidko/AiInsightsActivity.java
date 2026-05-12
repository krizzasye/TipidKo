package com.example.tipidko;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.FirebaseAuth;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AiInsightsActivity extends AppCompatActivity {

    private ImageView navHome, navAdd, navBudget, navGoal, navHistory, navAI;

    private ProgressBar loadingBar;

    private LinearLayout suggestionsContainer;

    private TextView aiScoreText, tvScoreNumber;
    private ProgressBar scoreProgress;

    private final OkHttpClient client = new OkHttpClient();

    private static final String PREFS_NAME = "AllowancePrefs";

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_insights);

        ImageView btnRefresh = findViewById(R.id.btnRefresh);
        btnRefresh.setOnClickListener(v -> {

            // 🔄 Rotate animation
            btnRefresh.animate().rotationBy(360).setDuration(600);

            refreshInsights();  // refresh AI insights
        });


        navHome = findViewById(R.id.navHome);
        navAdd = findViewById(R.id.navAdd);
        navBudget = findViewById(R.id.navBudget);
        navGoal = findViewById(R.id.navGoal);
        navHistory = findViewById(R.id.navHistory);
        navAI = findViewById(R.id.navAI);

        suggestionsContainer = findViewById(R.id.aiSuggestionsContainer);

        aiScoreText = findViewById(R.id.aiScoreText);
        tvScoreNumber = findViewById(R.id.tvScoreNumber);
        scoreProgress = findViewById(R.id.scoreProgress);

        loadingBar = findViewById(R.id.loadingBar);

        navHome.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        navAdd.setOnClickListener(v -> startActivity(new Intent(this, AddExpenseActivity.class)));
        navBudget.setOnClickListener(v -> startActivity(new Intent(this, AllowanceSetupActivity.class)));
        navGoal.setOnClickListener(v -> startActivity(new Intent(this, SavingsGoalsActivity.class)));
        navHistory.setOnClickListener(v -> startActivity(new Intent(this, TransactionHistoryActivity.class)));

        generateAiInsights();
    }

    private void refreshInsights() {
        // Show loading bar
        loadingBar.setVisibility(View.VISIBLE);

        // Clear old suggestions
        suggestionsContainer.removeAllViews();

        // Update score text
        aiScoreText.setText("Refreshing insights...");

        // Simulate loading delay (or replace with regenerate AI call)
        new android.os.Handler().postDelayed(() -> {

            // Regenerate AI content
            generateAiInsights();

            aiScoreText.setText("Updated!");
            loadingBar.setVisibility(View.GONE);


        }, 1200);
    }


    /**
     * Read REAL values from SharedPreferences
     */
    private String getSpendingSummary() {

        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);


        // 🔹 Core allowance state
        float currentAllowance = prefs.getFloat("allowance", 0f);                 // after any reset / leftover logic
        float baseAllowance = prefs.getFloat("baseAllowance", currentAllowance);  // what user actually set
        float remainingFromLastDay = prefs.getFloat("remainingFromLastDay", 0f);  // leftover carried
        float spentToday = prefs.getFloat("spentToday", 0f);

        // 🔹 Category spending today
        float spentFood = prefs.getFloat("spentFood", 0f);
        float spentTransport = prefs.getFloat("spentTransport", 0f);
        float spentSupplies = prefs.getFloat("spentSupplies", 0f);
        float spentSavings = prefs.getFloat("spentSavings", 0f);
        float spentOthers = prefs.getFloat("spentOthers", 0f);

        // 🔹 Planned category budgets (from AllowanceSetupActivity)
        float budgetFood = prefs.getFloat("food", 0f);
        float budgetTransport = prefs.getFloat("transport", 0f);
        float budgetSupplies = prefs.getFloat("school", 0f);  // saved as "school"
        float budgetSavings = prefs.getFloat("savings", 0f);
        float budgetOthers = prefs.getFloat("others", 0f);

        // 🔹 Meta info
        int transactionsToday = prefs.getInt("transactionsToday", 0);
        String frequency = prefs.getString("frequency", "Daily");            // "Daily", "Weekly", "Monthly"
        String allowanceMode = prefs.getString("allowanceMode", "daily");    // "daily", "weekly", "monthly"

        float remainingBalance = Math.max(currentAllowance - spentToday, 0f);

        // 🔹 Derived metrics
        float overallUsagePct = baseAllowance > 0 ? (spentToday / baseAllowance) * 100f : 0f;
        float foodUsageOfBudget = budgetFood > 0 ? (spentFood / budgetFood) * 100f : 0f;
        float transportUsageOfBudget = budgetTransport > 0 ? (spentTransport / budgetTransport) * 100f : 0f;
        float suppliesUsageOfBudget = budgetSupplies > 0 ? (spentSupplies / budgetSupplies) * 100f : 0f;
        float savingsPctOfBase = baseAllowance > 0 ? (spentSavings / baseAllowance) * 100f : 0f;

        // 🔹 Build a structured summary string for the AI
        StringBuilder sb = new StringBuilder();

        sb.append("allowance_summary {\n");
        sb.append("  allowance_mode: ").append(allowanceMode).append(" (display: ").append(frequency).append(")\n");
        sb.append("  base_allowance: ").append(baseAllowance).append("\n");
        sb.append("  current_allowance_after_resets: ").append(currentAllowance).append("\n");
        sb.append("  remaining_from_last_day: ").append(remainingFromLastDay).append("\n");
        sb.append("  spent_today_total: ").append(spentToday).append("\n");
        sb.append("  remaining_balance_today: ").append(remainingBalance).append("\n");
        sb.append("  transactions_today: ").append(transactionsToday).append("\n");
        sb.append("  overall_usage_pct_of_base: ").append(overallUsagePct).append("\n");
        sb.append("}\n\n");

        sb.append("category_budgets_and_spending {\n");
        sb.append("  food { budget: ").append(budgetFood).append(", spent_today: ").append(spentFood)
                .append(", usage_pct_of_budget: ").append(foodUsageOfBudget).append(" }\n");
        sb.append("  transport { budget: ").append(budgetTransport).append(", spent_today: ").append(spentTransport)
                .append(", usage_pct_of_budget: ").append(transportUsageOfBudget).append(" }\n");
        sb.append("  supplies { budget: ").append(budgetSupplies).append(", spent_today: ").append(spentSupplies)
                .append(", usage_pct_of_budget: ").append(suppliesUsageOfBudget).append(" }\n");
        sb.append("  savings { budget: ").append(budgetSavings).append(", saved_today: ").append(spentSavings)
                .append(", savings_pct_of_base_allowance: ").append(savingsPctOfBase).append(" }\n");
        sb.append("  others { budget: ").append(budgetOthers).append(", spent_today: ").append(spentOthers).append(" }\n");
        sb.append("}\n");

        return sb.toString();
    }


    private void generateAiInsights() {

        loadingBar.setVisibility(View.VISIBLE);
        suggestionsContainer.removeAllViews();
        aiScoreText.setText("Loading financial analysis...");

        String spendingSummary = getSpendingSummary();

/** 🔥 Smarter AI prompt with deeper rules */
        String prompt =
                "You are an AI financial coach for a Filipino student managing their allowance.\n" +
                        "You will receive structured data about their current allowance, category budgets, today's spending, and behavior.\n\n" +
                        "Your goals:\n" +
                        "- Encourage healthy habits in a friendly, student-friendly tone.\n" +
                        "- Detect overspending, especially if a category's usage_pct_of_budget > 100 or is much higher than others.\n" +
                        "- Notice if there are many small transactions (possible impulse spending).\n" +
                        "- Praise savings and leftover usage when appropriate.\n" +
                        "- Consider the allowance mode (daily/weekly/monthly) when judging if spending is risky.\n\n" +
                        "You MUST return STRICT JSON ONLY.\n\n" +
                        "1. Produce EXACTLY 5 suggestions obeying these rules:\n" +
                        "- MAX 2 suggestions with type = \"warning\".\n" +
                        "- At least 1 suggestion with type = \"tip\".\n" +
                        "- At least 1 suggestion with type = \"recommendation\".\n" +
                        "- At least 1 suggestion with type = \"achievement\" IF savings or leftover-based savings > 0.\n" +
                        "- 'type' must be one of: \"warning\", \"tip\", \"recommendation\", \"achievement\".\n" +
                        "- No duplicate warnings (each warning must talk about a different issue).\n" +
                        "- At least 1 suggestion must focus on the MOST overused category (for example Food if its usage_pct_of_budget is highest).\n" +
                        "- Each suggestion must have: type, title, description, action.\n" +
                        "- description should include peso amounts (₱) when relevant and be specific.\n" +
                        "- action should be a short, actionable next step (e.g. \"Set a weekly food limit\" or \"Review today's expenses\").\n\n" +
                        "2. Compute a financial_health_score (0–100):\n" +
                        "- Start at 100.\n" +
                        "- Deduct points for: high % of allowance used, overspending categories, many impulse-like transactions, no savings.\n" +
                        "- Add or keep points for: saving money, low spending vs allowance, balanced category use.\n" +
                        "- Round to an integer.\n\n" +
                        "3. Provide score_interpretation:\n" +
                        "- 0–49: \"Needs improvement\" style.\n" +
                        "- 50–69: \"Be careful\" style.\n" +
                        "- 70–84: \"Good but can improve\" style.\n" +
                        "- 85–100: \"Strong habits\" style.\n" +
                        "- One concise sentence, friendly tone.\n\n" +
                        "4. (Optional but recommended) Add these extra fields for deeper UI in the future:\n" +
                        "- detected_patterns: array of short strings like [\"overspending_food\", \"few_transactions\", \"good_savings\"]\n" +
                        "- category_warnings: array of human-readable strings about specific categories if any.\n" +
                        "- savings_analysis: one sentence about savings behavior.\n\n" +
                        "You MUST return STRICT JSON ONLY in this shape (you may include extra keys, but these are required):\n" +
                        "{\n" +
                        "  \"suggestions\": [\n" +
                        "    {\"type\":\"warning\",\"title\":\"\",\"description\":\"\",\"action\":\"\"}\n" +
                        "  ],\n" +
                        "  \"financial_health_score\": 0,\n" +
                        "  \"score_interpretation\": \"\",\n" +
                        "  \"detected_patterns\": [],\n" +
                        "  \"category_warnings\": [],\n" +
                        "  \"savings_analysis\": \"\"\n" +
                        "}\n\n" +
                        "Here is the user's current financial data:\n" +
                        spendingSummary;

        // Try the first model in the list
        tryModelAtIndex(prompt, 0);
    }

    // List of free models to try in order (if one is rate-limited, try the next)
    private static final String[] FREE_MODELS = {
            "google/gemma-4-26b-a4b-it:free"
    };

    private void tryModelAtIndex(String prompt, int modelIndex) {
        if (modelIndex >= FREE_MODELS.length) {
            // All models failed — use local fallback
            Log.w("AI_ERROR", "All free models rate-limited. Using local fallback.");
            runOnUiThread(() -> {
                Toast.makeText(this, "AI models busy. Using offline analysis.", Toast.LENGTH_SHORT).show();
                fallbackMode();
            });
            return;
        }

        String model = FREE_MODELS[modelIndex];
        Log.d("AI_MODEL", "Trying model: " + model);

        JSONObject json = new JSONObject();
        try {
            json.put("model", model);

            JSONArray messages = new JSONArray();
            JSONObject userMessage = new JSONObject();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);

            messages.put(userMessage);
            json.put("messages", messages);
        } catch (Exception ignored) {
        }

        RequestBody body = RequestBody.create(
                json.toString(),
                MediaType.get("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Authorization", "Bearer " + BuildConfig.OPENROUTER_KEY)
                .addHeader("Content-Type", "application/json")
                .addHeader("HTTP-Referer", "https://tipidko.app")
                .addHeader("X-Title", "TipidKo")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // Network error — try next model
                Log.e("AI_ERROR", "Network error with " + model + ": " + e.getMessage());
                tryModelAtIndex(prompt, modelIndex + 1);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "No body";
                    int code = response.code();
                    Log.e("AI_ERROR", "HTTP " + code + " from " + model + ": " + errorBody);

                    if (code == 429 || code == 404 || code == 503) {
                        // Rate-limited, not found, or unavailable — try next model
                        tryModelAtIndex(prompt, modelIndex + 1);
                    } else {
                        runOnUiThread(() -> {
                            loadingBar.setVisibility(View.GONE);
                            Toast.makeText(AiInsightsActivity.this, "AI Error (HTTP " + code + ")", Toast.LENGTH_LONG).show();
                            fallbackMode();
                        });
                    }
                    return;
                }

                try {
                    String text = new JSONObject(response.body().string())
                            .getJSONArray("choices")
                            .getJSONObject(0)
                            .getJSONObject("message")
                            .getString("content");

                    Log.d("AI_RAW", "Success with " + model);
                    Log.d("AI_RAW", text);

                    String cleaned = cleanAIText(text);
                    String jsonOnly = extractJSON(cleaned);

                    runOnUiThread(() -> {
                        if (jsonOnly == null) {
                            fallbackMode();
                        } else {
                            parseJSONResponse(jsonOnly);
                        }
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> fallbackMode());
                }
            }
        });
    }

    /**
     * FILTER: max 2 warnings
     */
    private JSONArray filterWarnings(JSONArray arr) {
        try {
            List<JSONObject> out = new ArrayList<>();
            int warnings = 0;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);

                if (o.getString("type").equals("warning")) {
                    if (warnings < 2) {
                        out.add(o);
                        warnings++;
                    }
                } else {
                    out.add(o);
                }
            }

            JSONArray finalArr = new JSONArray();
            for (int i = 0; i < Math.min(out.size(), 5); i++)
                finalArr.put(out.get(i));

            return finalArr;

        } catch (Exception ignored) {
            return arr;
        }
    }

    private void parseJSONResponse(String output) {

        try {
            JSONObject root = new JSONObject(output);

            JSONArray suggestions = filterWarnings(root.getJSONArray("suggestions"));

            int score = root.getInt("financial_health_score");
            String interpretation = root.getString("score_interpretation");

            tvScoreNumber.setText(score + "/100");
            aiScoreText.setText(interpretation);
            scoreProgress.setProgress(score);

            suggestionsContainer.removeAllViews();
            LayoutInflater inflater = LayoutInflater.from(this);

            for (int i = 0; i < suggestions.length(); i++) {
                JSONObject sug = suggestions.getJSONObject(i);


                View card = inflater.inflate(R.layout.item_ai_suggestion, suggestionsContainer, false);

                ImageView icon = card.findViewById(R.id.suggestionIcon);
                TextView title = card.findViewById(R.id.suggestionTitle);
                TextView desc = card.findViewById(R.id.suggestionDescription);
                Button action = card.findViewById(R.id.aiSuggestionAction);
                CardView cardView = card.findViewById(R.id.suggestionCard);
                TextView badge = card.findViewById(R.id.suggestionTypeBadge);

                try {
                    String type = sug.getString("type");
                    String actionText = sug.optString("action", "").trim();

                    // Title + description
                    title.setText(sug.getString("title"));
                    desc.setText(sug.getString("description"));

                    // Badge
                    badge.setText(type.substring(0, 1).toUpperCase() + type.substring(1));

                    // BUTTON HANDLER (FIXED)
                    if (actionText.isEmpty()) {
                        action.setVisibility(View.GONE);
                    } else {
                        action.setVisibility(View.VISIBLE);
                        action.setText(actionText);

                        // IMPORTANT: Use handleAiAction — NOT handleFallbackAction
                        action.setOnClickListener(v -> handleAiAction(type, actionText));
                    }

                    // Colors + icons
                    switch (type) {
                        case "achievement":
                            cardView.setCardBackgroundColor(Color.parseColor("#E8FFF1"));
                            badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#34D399")));
                            icon.setImageResource(R.drawable.ic_achievements);
                            break;

                        case "tip":
                            cardView.setCardBackgroundColor(Color.parseColor("#EEF2FF"));
                            badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#6366F1")));
                            icon.setImageResource(R.drawable.ic_tip);
                            break;

                        case "warning":
                            cardView.setCardBackgroundColor(Color.parseColor("#FFF7ED"));
                            badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F97316")));
                            icon.setImageResource(R.drawable.ic_warning);
                            break;

                        default:
                            cardView.setCardBackgroundColor(Color.parseColor("#ECFEFF"));
                            badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#06B6D4")));
                            icon.setImageResource(R.drawable.ic_recommendation);
                    }

                } catch (Exception ignored) {
                }

                suggestionsContainer.addView(card);
            }


            loadingBar.setVisibility(View.GONE);

        } catch (Exception e) {
            fallbackMode();
        }
    }

    private void handleAiAction(String type, String actionText) {

        String action = actionText.toLowerCase();

        // ---- NAVIGATION LOGIC BASED ON ACTION TEXT ----

        // Spending / tracking / reviewing → History
        if (action.contains("track") ||
                action.contains("review") ||
                action.contains("history")) {

            startActivity(new Intent(this, TransactionHistoryActivity.class));
            return;
        }

        // Saving / goals / continue saving → Goals screen
        if (action.contains("saving") ||
                action.contains("save") ||
                action.contains("goal")) {

            startActivity(new Intent(this, SavingsGoalsActivity.class));
            return;
        }

        // Budgeting → AllowanceSetup
        if (action.contains("budget") ||
                action.contains("plan")) {

            startActivity(new Intent(this, AllowanceSetupActivity.class));
            return;
        }

        // Default fallback
        startActivity(new Intent(this, MainActivity.class));
    }

    // Extracts ONLY the pure JSON body from the AI response
    private String extractJSON(String text) {
        if (text == null) return null;

        int start = text.indexOf("{");
        int end = text.lastIndexOf("}");

        if (start == -1 || end == -1 || end <= start) return null;

        return text.substring(start, end + 1);
    }

    // Removes markdown/code fences/bad quotes from AI output
    private String cleanAIText(String raw) {
        if (raw == null) return null;

        return raw.replace("```json", "")
                .replace("```JSON", "")
                .replace("```", "")
                .replace("“", "\"")
                .replace("”", "\"")
                .trim();
    }

    // --------------------------------------------------------------------
    // 🔥 FALLBACK ACTION HANDLER
    // --------------------------------------------------------------------
    // Helper to create suggestion JSON
    private void addSuggestion(List<JSONObject> list,
                               String type,
                               String title,
                               String description,
                               String action,
                               String actionType) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", type);               // "warning" | "tip" | "achievement" | "recommendation"
            obj.put("title", title);
            obj.put("description", description);
            obj.put("action", action);           // button text, can be ""
            obj.put("actionType", actionType);   // "history" | "goals" | "budget" | "add_expense" | "none"
            list.add(obj);
        } catch (Exception ignored) {}
    }

    // Centralized navigation based on actionType (matches your YES mapping)
    private void navigateActionType(String actionType) {
        if (actionType == null) actionType = "none";

        switch (actionType) {
            case "history":
                startActivity(new Intent(this, TransactionHistoryActivity.class));
                break;
            case "goals":
                startActivity(new Intent(this, SavingsGoalsActivity.class));
                break;
            case "budget":
                startActivity(new Intent(this, AllowanceSetupActivity.class));
                break;
            case "add_expense":
                startActivity(new Intent(this, AddExpenseActivity.class));
                break;
            case "none":
            default:
                // no navigation; optional: small Toast
                Toast.makeText(this, "Nice choice! Keep tracking your progress.", Toast.LENGTH_SHORT).show();
                break;
        }
    }
    private void fallbackMode() {

        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME + "_" + userId, MODE_PRIVATE);


        // ----- RAW DATA -----
        float allowance = prefs.getFloat("allowance", 0f);
        float spent = prefs.getFloat("spentToday", 0f);
        float spentSavings = prefs.getFloat("spentSavings", 0f);


        float spentFood = prefs.getFloat("spentFood", 0f);
        float spentTransport = prefs.getFloat("spentTransport", 0f);
        float spentSupplies = prefs.getFloat("spentSupplies", 0f);
        float spentOthers = prefs.getFloat("spentOthers", 0f);

        float budgetFood = prefs.getFloat("food", 0f);
        float budgetTransport = prefs.getFloat("transport", 0f);
        float budgetSupplies = prefs.getFloat("school", 0f);
        float budgetSavings = prefs.getFloat("savings", 0f);
        float budgetOthers = prefs.getFloat("others", 0f);

        int transactions = prefs.getInt("transactionsToday", 0);

        // Optional / placeholder keys for last period & goals (adjust to your real storage)
        float lastPeriodSpent = prefs.getFloat("lastWeekSpent", 0f); // if you store last week/period
        int goalsCount = prefs.getInt("goalsCount", 0);              // number of savings goals
        float mainGoalProgress = prefs.getFloat("mainGoalProgress", 0f); // 0–100 progress of main goal

        // ----- DERIVED METRICS -----
        float remaining = Math.max(allowance - spent, 0f);
        float spendingPct = allowance > 0 ? (spent / allowance) * 100f : 0f;

        float foodPct = (budgetFood > 0) ? (spentFood / budgetFood) * 100f : 0f;
        float transportPct = (budgetTransport > 0) ? (spentTransport / budgetTransport) * 100f : 0f;
        float suppliesPct = (budgetSupplies > 0) ? (spentSupplies / budgetSupplies) * 100f : 0f;

        int categoriesUsed = 0;
        if (spentFood > 0) categoriesUsed++;
        if (spentTransport > 0) categoriesUsed++;
        if (spentSupplies > 0) categoriesUsed++;
        if (spentSavings > 0) categoriesUsed++;
        if (spentOthers > 0) categoriesUsed++;

        // ----- BUILD SUGGESTIONS USING RULES -----
        List<JSONObject> rawSuggestions = new ArrayList<>();

        // RULE 1: Critical Overspending
        if (spendingPct > 100f) {
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "Budget Exceeded!",
                    "You have spent ₱" + String.format("%.0f", spent) +
                            ", which is " + String.format("%.0f", spendingPct) +
                            "% of your allowance. Review your expenses immediately.",
                    "Review expenses now",
                    "history"
            );
        }

        // RULE 2: High Spending Warning (80–100%)
        if (spendingPct > 80f && spendingPct <= 100f) {
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "High Spending Alert",
                    "You already used " + String.format("%.0f", spendingPct) +
                            "% of your allowance. Be extra careful with your next purchases.",
                    "Track carefully",
                    "history"
            );
        }

        // RULE 3: Excellent Spending (<50% and >0)
        if (spendingPct < 50f && spent > 0f) {
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "Excellent Budget Management!",
                    "Nice job! You only spent ₱" + String.format("%.0f", spent) +
                            " out of ₱" + String.format("%.0f", allowance) +
                            ". That's " + String.format("%.0f", spendingPct) + "% of your allowance.",
                    "Keep it up!",
                    "none"
            );
        }

        // RULE 4: Food Budget Exceeded
        if (budgetFood > 0 && spentFood > budgetFood) {
            float over = spentFood - budgetFood;
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "Food Budget Exceeded",
                    "You've spent ₱" + String.format("%.0f", spentFood) +
                            " on food, exceeding your ₱" + String.format("%.0f", budgetFood) +
                            " food budget by ₱" + String.format("%.0f", over) + ". Try cheaper options or bring baon.",
                    "View food expenses",
                    "history"
            );
        }

        // RULE 5: Food Budget Nearly Used (80–100%)
        if (budgetFood > 0 && foodPct > 80f && foodPct <= 100f) {
            addSuggestion(
                    rawSuggestions,
                    "recommendation",
                    "Food Budget Nearly Used",
                    "Your food spending is already " + String.format("%.0f", foodPct) +
                            "% of your food budget. Plan your next meals carefully.",
                    "Plan meals",
                    "none"
            );
        }

        // RULE 6: Smart Food Spending (<70% of budget)
        if (budgetFood > 0 && spentFood > 0f && foodPct < 70f) {
            float saved = budgetFood - spentFood;
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "Smart Food Spending!",
                    "Nice! You only used " + String.format("%.0f", foodPct) +
                            "% of your food budget and saved around ₱" + String.format("%.0f", saved) + " today.",
                    "Continue saving",
                    "none"
            );
        }

        // RULE 7: Transport Budget Exceeded
        if (budgetTransport > 0 && spentTransport > budgetTransport) {
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "Transport Budget Exceeded",
                    "Your transport spending of ₱" + String.format("%.0f", spentTransport) +
                            " is above your ₱" + String.format("%.0f", budgetTransport) +
                            " transport budget. Consider walking, carpooling, or combining trips.",
                    "View transport expenses",
                    "history"
            );
        }

        // RULE 8: Transport Savings (<50% of budget)
        if (budgetTransport > 0 && spentTransport > 0f && transportPct < 50f) {
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "Great Transport Savings!",
                    "You only used " + String.format("%.0f", transportPct) +
                            "% of your transport budget. Great job saving on trips!",
                    "Keep going",
                    "none"
            );
        }

        // RULE 9: Supplies Budget Exceeded
        if (budgetSupplies > 0 && spentSupplies > budgetSupplies) {
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "School Supplies Over Budget",
                    "Your school supplies spending (₱" + String.format("%.0f", spentSupplies) +
                            ") is above your ₱" + String.format("%.0f", budgetSupplies) +
                            " budget. Try looking for cheaper or second-hand options.",
                    "View supplies expenses",
                    "history"
            );
        }

        // RULE 10: Savings Achievement (any savings > 0)
        if (spentSavings > 0f) {
            float savingsPctOfAllowance = allowance > 0 ? (spentSavings / allowance) * 100f : 0f;
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "Saving Money Successfully!",
                    "You set aside ₱" + String.format("%.0f", spentSavings) +
                            " today (" + String.format("%.0f", savingsPctOfAllowance) +
                            "% of your allowance). Keep building that habit!",
                    "View savings goals",
                    "goals"
            );
        }

        // RULE 11: No Savings Warning (no savings, has remaining)
        if (spentSavings <= 0f && spent > 0f && remaining > 50f) {
            addSuggestion(
                    rawSuggestions,
                    "recommendation",
                    "Start Your Savings Habit",
                    "You still have ₱" + String.format("%.0f", remaining) +
                            " left but no savings today. Try moving a small part to savings.",
                    "Add savings expense",
                    "add_expense"
            );
        }

        // RULE 16: Many Small Purchases (just use transactionsToday)
        if (transactions > 15) {
            addSuggestion(
                    rawSuggestions,
                    "tip",
                    "Many Small Purchases",
                    "You have " + transactions +
                            " transactions today. Too many small purchases can quickly add up. Consider planning your buys.",
                    "Review expenses",
                    "history"
            );
        }

        // RULE 17: No-Spend Day Achievement
        if (transactions == 0 && allowance > 0f) {
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "No-Spend Day Achievement!",
                    "You didn't spend anything today. That's a strong sign of discipline. Keep it up!",
                    "Nice!",
                    "none"
            );
        }

        // RULE 18: High 'Others' Spending (simple version: >100 and >30% of total spent)
        float othersPctOfSpent = spent > 0 ? (spentOthers / spent) * 100f : 0f;
        if (spentOthers > 100f && othersPctOfSpent > 30f) {
            addSuggestion(
                    rawSuggestions,
                    "warning",
                    "High 'Others' Spending",
                    "A big part of your expenses (₱" + String.format("%.0f", spentOthers) +
                            ") is in 'Others'. Try categorizing properly and watch out for impulse buys.",
                    "Check expenses",
                    "history"
            );
        }

        // RULE 19: Balanced Budget (≥3 categories used and spending <80%)
        if (categoriesUsed >= 3 && spendingPct < 80f) {
            addSuggestion(
                    rawSuggestions,
                    "achievement",
                    "Balanced Budget Management",
                    "You're using multiple categories while keeping your spending under " +
                            String.format("%.0f", spendingPct) + "% of your allowance. Good planning!",
                    "Keep tracking",
                    "none"
            );
        }

        // RULE 20: General Encouragement (if nothing triggered)
        if (rawSuggestions.isEmpty()) {
            addSuggestion(
                    rawSuggestions,
                    "tip",
                    "Keep Tracking Your Expenses",
                    "You’re on the right path. Continue tracking your expenses to better understand your spending habits.",
                    "Open history",
                    "history"
            );
        }

        // ----- PRIORITIZE (warnings → achievements → recommendations → tips) -----
        List<JSONObject> prioritized = new ArrayList<>();

        for (JSONObject s : rawSuggestions) {
            if ("warning".equals(s.optString("type"))) prioritized.add(s);
        }
        for (JSONObject s : rawSuggestions) {
            if ("achievement".equals(s.optString("type"))) prioritized.add(s);
        }
        for (JSONObject s : rawSuggestions) {
            if ("recommendation".equals(s.optString("type"))) prioritized.add(s);
        }
        for (JSONObject s : rawSuggestions) {
            if ("tip".equals(s.optString("type"))) prioritized.add(s);
        }

        // limit to 5
        List<JSONObject> finalList = new ArrayList<>();
        for (int i = 0; i < Math.min(5, prioritized.size()); i++) {
            finalList.add(prioritized.get(i));
        }

        // ----- RENDER CARDS -----
        suggestionsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (JSONObject sug : finalList) {

            View card = inflater.inflate(R.layout.item_ai_suggestion, suggestionsContainer, false);

            ImageView icon = card.findViewById(R.id.suggestionIcon);
            TextView title = card.findViewById(R.id.suggestionTitle);
            TextView desc = card.findViewById(R.id.suggestionDescription);
            Button action = card.findViewById(R.id.aiSuggestionAction);
            CardView cardView = card.findViewById(R.id.suggestionCard);
            TextView badge = card.findViewById(R.id.suggestionTypeBadge);

            try {
                String type = sug.getString("type");
                String actionText = sug.optString("action", "").trim();
                String actionType = sug.optString("actionType", "none");

                title.setText(sug.getString("title"));
                desc.setText(sug.getString("description"));

                badge.setText(type.substring(0, 1).toUpperCase() + type.substring(1));

                if (actionText.isEmpty()) {
                    action.setVisibility(View.GONE);
                } else {
                    action.setVisibility(View.VISIBLE);
                    action.setText(actionText);
                    action.setOnClickListener(v -> navigateActionType(actionType));
                }

                switch (type) {
                    case "achievement":
                        cardView.setCardBackgroundColor(Color.parseColor("#E8FFF1"));
                        badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#34D399")));
                        icon.setImageResource(R.drawable.ic_achievements);
                        break;
                    case "tip":
                        cardView.setCardBackgroundColor(Color.parseColor("#EEF2FF"));
                        badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#6366F1")));
                        icon.setImageResource(R.drawable.ic_tip);
                        break;
                    case "warning":
                        cardView.setCardBackgroundColor(Color.parseColor("#FFF7ED"));
                        badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#F97316")));
                        icon.setImageResource(R.drawable.ic_warning);
                        break;
                    default: // recommendation
                        cardView.setCardBackgroundColor(Color.parseColor("#ECFEFF"));
                        badge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#06B6D4")));
                        icon.setImageResource(R.drawable.ic_recommendation);
                        break;
                }

            } catch (Exception ignored) {
            }

            suggestionsContainer.addView(card);
        }

        // ----- HEALTH SCORE (simple version based on your spec) -----
        int score = 100;

        if (spendingPct > 100f) {
            score -= 30;
        } else if (spendingPct > 80f) {
            score -= 15;
        }

        if (goalsCount == 0) {
            score -= 10;
        }

        if (mainGoalProgress > 50f) {
            score += 10;
        }

        if (score < 0) score = 0;
        if (score > 100) score = 100;

        String scoreText;
        if (score >= 80) {
            scoreText = "Excellent financial habits!";
        } else if (score >= 60) {
            scoreText = "Good, with room for improvement";
        } else {
            scoreText = "Needs attention";
        }

        tvScoreNumber.setText(score + "/100");
        aiScoreText.setText(scoreText);
        scoreProgress.setProgress(score);

        loadingBar.setVisibility(View.GONE);
    }
}