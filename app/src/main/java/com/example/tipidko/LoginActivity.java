package com.example.tipidko;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private EditText etUserInput, etPassword;
    private Button btnLogin;
    private TextView tabSignup, tvForgotPassword;
    private CheckBox cbRememberMe;

    private ImageView ivTogglePassword;
    private boolean passVisible = false;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        prefs = getSharedPreferences("loginData", MODE_PRIVATE);

        // Auto-login if user is already logged in
        if (mAuth.getCurrentUser() != null) {
            goToHome();
            return;
        }

        initViews();
        loadSavedLogin();
        setupPasswordToggle();

        btnLogin.setOnClickListener(v -> doLogin());
        tabSignup.setOnClickListener(v -> goToSignup());
        tvForgotPassword.setOnClickListener(v -> goToForgotPassword());
    }

    private void initViews() {
        etUserInput = findViewById(R.id.etStudentId);
        etPassword = findViewById(R.id.etPassword);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        btnLogin = findViewById(R.id.btnLogin);
        tabSignup = findViewById(R.id.tabSignup);
        cbRememberMe = findViewById(R.id.checkRemember);
        tvForgotPassword = findViewById(R.id.forgotPassword);

        // Better hint for users
        etUserInput.setHint("Email or Student ID");
    }

    private void loadSavedLogin() {
        boolean remembered = prefs.getBoolean("rememberChecked", false);

        if (remembered) {
            etUserInput.setText(prefs.getString("savedUser", ""));
            etPassword.setText(prefs.getString("savedPass", ""));
            cbRememberMe.setChecked(true);
        }
    }

    private void setupPasswordToggle() {
        ivTogglePassword.setOnClickListener(v -> {
            passVisible = !passVisible;
            etPassword.setInputType(passVisible
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
            );
            ivTogglePassword.setImageResource(passVisible
                    ? R.drawable.ic_eye_open
                    : R.drawable.ic_eye_closed);
            etPassword.setSelection(etPassword.length());
        });
    }

    private void doLogin() {
        String userInput = etUserInput.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (userInput.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter both fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Login directly if input is email
        if (userInput.contains("@")) {
            loginWithEmail(userInput, password);
            return;
        }

        // Otherwise search by Student ID
        db.collection("users")
                .whereEqualTo("studentID", userInput)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.isEmpty()) {
                        showError("Student ID not found!");
                    } else {
                        String email = snapshot.getDocuments().get(0).getString("email");
                        loginWithEmail(email, password);
                    }
                })
                .addOnFailureListener(e -> showError("Error checking Student ID"));
    }

    private void loginWithEmail(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        showError(task.getException().getMessage());
                        return;
                    }

                    // ⭐ FIX: Clear leftover guest data after login
                    getSharedPreferences("AllowancePrefs_guest", MODE_PRIVATE)
                            .edit().clear().apply();

                    getSharedPreferences("SavingsPrefs_guest", MODE_PRIVATE)
                            .edit().clear().apply();

                    saveLoginIfNeeded();
                    goToHome();
                });
    }


    private void saveLoginIfNeeded() {
        SharedPreferences.Editor editor = prefs.edit();

        if (cbRememberMe.isChecked()) {
            editor.putString("savedUser", etUserInput.getText().toString());
            editor.putString("savedPass", etPassword.getText().toString());
            editor.putBoolean("rememberChecked", true);
        } else {
            editor.clear();
        }

        editor.apply();
    }

    private void goToHome() {
        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish();
    }

    private void showError(String msg) {
        Toast.makeText(this, "Login failed: " + msg, Toast.LENGTH_SHORT).show();
    }

    private void goToSignup() {
        startActivity(new Intent(LoginActivity.this, SignupActivity.class));
        finish();
    }

    private void goToForgotPassword() {
        startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
    }
}
