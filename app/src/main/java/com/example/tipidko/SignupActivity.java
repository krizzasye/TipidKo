package com.example.tipidko;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {

    private EditText etFullName, etStudentID, etEmail, etPassword, etConfirmPassword;
    private ImageView ivTogglePass, ivToggleConfirm;
    private Button btnSignUp;
    private ProgressBar progressBar;

    private boolean passVisible = false, confirmVisible = false;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private static final String ALLOWANCE_PREFS = "AllowancePrefs_";
    private static final String SAVINGS_PREFS = "SavingsPrefs_";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupPasswordToggles();

        btnSignUp.setOnClickListener(v -> validateAndRegister());

        TextView loginTab = findViewById(R.id.tabLogin);
        loginTab.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void initViews() {
        etFullName = findViewById(R.id.editTextFullName);
        etStudentID = findViewById(R.id.editTextStudentID);
        etEmail = findViewById(R.id.editTextEmail);
        etPassword = findViewById(R.id.editTextPassword);
        etConfirmPassword = findViewById(R.id.editTextConfirmPassword);

        ivTogglePass = findViewById(R.id.ivTogglePass);
        ivToggleConfirm = findViewById(R.id.ivToggleConfirm);

        btnSignUp = findViewById(R.id.btnSignUp);
        progressBar = findViewById(R.id.progressBar);

        progressBar.setVisibility(ProgressBar.GONE);
    }

    private void setupPasswordToggles() {
        ivTogglePass.setOnClickListener(v -> {
            passVisible = !passVisible;
            etPassword.setInputType(passVisible
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
            );
            ivTogglePass.setImageResource(passVisible ? R.drawable.ic_eye_open : R.drawable.ic_eye_closed);
            etPassword.setSelection(etPassword.length());
        });

        ivToggleConfirm.setOnClickListener(v -> {
            confirmVisible = !confirmVisible;
            etConfirmPassword.setInputType(confirmVisible
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
            );
            ivToggleConfirm.setImageResource(confirmVisible ? R.drawable.ic_eye_open : R.drawable.ic_eye_closed);
            etConfirmPassword.setSelection(etConfirmPassword.length());
        });
    }

    private void validateAndRegister() {
        String fullName = etFullName.getText().toString().trim();
        String studentID = etStudentID.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            etFullName.setError("Full name is required!");
            return;
        }
        // Student ID OPTIONAL – no need to require it
        if (TextUtils.isEmpty(studentID)) {
            studentID = "";
        }
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required!");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid email format!");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required!");
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords do not match!");
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters!");
            return;
        }

        progressBar.setVisibility(ProgressBar.VISIBLE);

// Make final copies for Firebase lambdas
        final String fFullName = fullName;
        final String fStudentID = studentID;
        final String fEmail = email;
        final String fPassword = password;

// If student ID is empty, skip checking and continue
        if (fStudentID.isEmpty()) {
            createFirebaseUser(fFullName, fStudentID, fEmail, fPassword);
            return;
        }

// If student ID is provided, check if it already exists
        db.collection("users")
                .whereEqualTo("studentID", fStudentID)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        progressBar.setVisibility(ProgressBar.GONE);
                        etStudentID.setError("Student ID already in use!");
                        Toast.makeText(this, "This Student ID already exists.", Toast.LENGTH_LONG).show();
                    } else {
                        createFirebaseUser(fFullName, fStudentID, fEmail, fPassword);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("SIGNUP", "Student ID validation error", e);
                    progressBar.setVisibility(ProgressBar.GONE);
                    Toast.makeText(this, "Error checking Student ID. Please try again.", Toast.LENGTH_LONG).show();
                });


    }

    private void createFirebaseUser(String fullName, String studentID, String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (!task.isSuccessful()) {
                        progressBar.setVisibility(ProgressBar.GONE);
                        Log.e("SIGNUP", "Auth error", task.getException());
                        Toast.makeText(this, "Signup error: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }

                    FirebaseUser user = mAuth.getCurrentUser();
                    if (user == null) return;

                    // Update FirebaseAuth profile
                    user.updateProfile(
                            new UserProfileChangeRequest.Builder()
                                    .setDisplayName(fullName)
                                    .build()
                    ).addOnCompleteListener(profileTask -> saveUserToFirestore(user, fullName, studentID, email));
                });
    }

    private void saveUserToFirestore(FirebaseUser user, String fullName, String studentID, String email) {

        Map<String, Object> userData = new HashMap<>();
        userData.put("fullName", fullName);
        userData.put("studentID", studentID);
        userData.put("email", email);

        db.collection("users").document(user.getUid())
                .set(userData)
                .addOnSuccessListener(unused -> {

                    // 🔥 CLEAR OLD GUEST PREFS so new accounts don't inherit old data
                    getSharedPreferences("AllowancePrefs_guest", MODE_PRIVATE)
                            .edit().clear().apply();

                    getSharedPreferences("SavingsPrefs_guest", MODE_PRIVATE)
                            .edit().clear().apply();

                    // 🔥 Initialize user-specific SharedPreferences
                    initializeUserPrefs(user.getUid());

                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show();

                    mAuth.signOut();

                    startActivity(new Intent(SignupActivity.this, LoginActivity.class));
                    finish();

                })
                .addOnFailureListener(e -> {
                    Log.e("SIGNUP", "Firestore save error", e);

                    // ROLLBACK if saving Firestore failed
                    user.delete();

                    progressBar.setVisibility(ProgressBar.GONE);
                    Toast.makeText(this, "Error saving user data. Please try again.", Toast.LENGTH_LONG).show();
                });
    }

    private void initializeUserPrefs(String userId) {
        // Allowance prefs
        getSharedPreferences(ALLOWANCE_PREFS + userId, MODE_PRIVATE)
                .edit()
                .putFloat("allowance", 0f)
                .putFloat("spentToday", 0f)
                .putString("frequency", "Daily")
                .apply();

        // Savings prefs
        getSharedPreferences(SAVINGS_PREFS + userId, MODE_PRIVATE)
                .edit()
                .putString("GOALS_JSON", "[]")
                .apply();
    }
}
