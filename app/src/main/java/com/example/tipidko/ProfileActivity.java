package com.example.tipidko;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.yalantis.ucrop.UCrop;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    EditText etFullName, etStudentId;
    TextView tvAllowanceValue, tvFrequency;
    Button btnEdit;
    Button btnUpdateBudget, btnLogout, btnDeleteAccount;
    ImageView imgProfile;
    ProgressBar progressBar;

    FirebaseUser currentUser;
    FirebaseFirestore db;

    SharedPreferences prefs;
    SharedPreferences.Editor editor;

    private boolean isEditing = false;

    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> cropLauncher; // (still unused but harmless)
    // For stats cards
    TextView tvRemainingBudget, tvTotalSaved;

    private static final String ALLOWANCE_PREFS = "AllowancePrefs";
    private static final String SAVINGS_PREFS = "SavingsPrefs";



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        prefs = getSharedPreferences("UserData", Context.MODE_PRIVATE);
        editor = prefs.edit();

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        db = FirebaseFirestore.getInstance();

        initViews();
        btnEdit.bringToFront();
        btnEdit.setClickable(true);
        btnEdit.setEnabled(true);

        initActivityResultLaunchers();

        // Ask for basic permissions (camera + storage) once
        permissionLauncher.launch(new String[]{
                Manifest.permission.CAMERA,
                Manifest.permission.READ_EXTERNAL_STORAGE
        });

        setEditFieldsEnabled(false); // start as read-only

        loadUserDataFirestore();   // full name, student id, profile pic (local first)
        loadBudgetData();          // local allowance + frequency
        loadProfileStatsCards();


        setupEditButton();
        setupProfileImageClick();
        setupBudgetButton();
        setupAccountButtons();
        setupBottomNavigation();
    }
    @Override
    protected void onResume() {
        super.onResume();
        loadBudgetData();        // refresh allowance + frequency
        loadProfileStatsCards(); // refresh remaining + saved
    }



    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        etStudentId = findViewById(R.id.etStudentId);
        tvAllowanceValue = findViewById(R.id.tvAllowanceValue);
        tvFrequency = findViewById(R.id.tvFrequency);
        btnEdit = findViewById(R.id.btnEdit);
        btnUpdateBudget = findViewById(R.id.btnUpdateBudget);
        btnLogout = findViewById(R.id.btnLogout);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        imgProfile = findViewById(R.id.imgProfile);

        // ⭐ Added
        tvRemainingBudget = findViewById(R.id.tvRemainingBudget);
        tvTotalSaved = findViewById(R.id.tvTotalSaved);

        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }
    }


    private void initActivityResultLaunchers() {
        // Permissions launcher
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    Boolean cameraGranted = result.getOrDefault(Manifest.permission.CAMERA, false);
                    Boolean storageGranted = result.getOrDefault(Manifest.permission.READ_EXTERNAL_STORAGE, false);

                    if (!cameraGranted || !storageGranted) {
                        Toast.makeText(this, "Permissions needed to change profile photo.", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Gallery result
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                this::handleGalleryResult
        );

        // Camera result
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                this::handleCameraResult
        );
    }

    // 🔥 Load Full Name, Student ID from Firestore, image from local storage (if any)
    private void loadUserDataFirestore() {
        if (currentUser == null) return;

        showLoading(true);

        db.collection("users").document(currentUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    showLoading(false);
                    if (doc.exists()) {
                        String fullName = doc.getString("fullName");
                        String studentId = doc.getString("studentID");
                        if (studentId == null || studentId.trim().isEmpty()) {
                            etStudentId.setText("No ID");
                        } else {
                            etStudentId.setText(studentId);
                        }

                        String profileImageUrl = doc.getString("profileImageUrl"); // we won't write to this, but it's fine

                        etFullName.setText(fullName);
                        etStudentId.setText(studentId);

                        // 1️⃣ Try local image first (per user)
                        String localUri = prefs.getString("profileImageUri_" + currentUser.getUid(), null);
                        if (localUri != null) {
                            Glide.with(ProfileActivity.this)
                                    .load(Uri.parse(localUri))
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_profile_placeholder)
                                    .into(imgProfile);
                        } else if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            // 2️⃣ Fallback to Firestore URL IF it exists (optional)
                            Glide.with(ProfileActivity.this)
                                    .load(profileImageUrl)
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_profile_placeholder)
                                    .into(imgProfile);
                        } else {
                            // 3️⃣ No image at all → placeholder
                            imgProfile.setImageResource(R.drawable.ic_profile_placeholder);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "Failed to load profile info", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadBudgetData() {
        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        SharedPreferences prefs = getSharedPreferences("AllowancePrefs_" + userId, MODE_PRIVATE);

        float allowance = prefs.getFloat("allowance", 0f);
        String frequency = prefs.getString("frequency", "Daily");

        // Show Allowance (₱0.00 format)
        if (tvAllowanceValue != null) {
            tvAllowanceValue.setText("₱" + String.format("%.2f", allowance));
        }

        // Show Frequency (Daily / Weekly / Monthly)
        if (tvFrequency != null) {
            tvFrequency.setText(frequency);
        }
    }


    // 🔥 Edit → Save toggle + pink highlight + small animation
    private void setupEditButton() {
        btnEdit.setOnClickListener(v -> {
            if (!isEditing) {
                // ENTER EDIT MODE
                isEditing = true;
                btnEdit.setText("Save");
                setEditFieldsEnabled(true);
                animateEditMode(true);
                Toast.makeText(this, "You can now edit your profile.", Toast.LENGTH_SHORT).show();
            } else {
                // SAVE MODE
                saveProfileChanges();
            }
        });
    }

    private void saveProfileChanges() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = etFullName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            Toast.makeText(this, "Full name cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }

// Student ID optional
        if (TextUtils.isEmpty(studentId)) {
            studentId = "";
        }


        showLoading(true);

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("fullName", fullName);
        updateData.put("studentID", studentId);

        db.collection("users").document(currentUser.getUid())
                .update(updateData)
                .addOnSuccessListener(aVoid -> {
                    showLoading(false);
                    Toast.makeText(ProfileActivity.this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();

                    isEditing = false;
                    btnEdit.setText("Edit");
                    setEditFieldsEnabled(false);
                    animateEditMode(false);
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(ProfileActivity.this, "Error updating profile.", Toast.LENGTH_SHORT).show();
                });
    }

    private void setEditFieldsEnabled(boolean enabled) {

        // Full name can be edited
        etFullName.setEnabled(enabled);
        etFullName.setFocusableInTouchMode(enabled);

        // Student ID CANNOT be edited (for security + uniqueness)
        etStudentId.setEnabled(false);
        etStudentId.setFocusable(false);

        // Profile image only editable in edit mode
        imgProfile.setClickable(enabled);
        imgProfile.setFocusable(enabled);
    }


    // ✨ Pink highlight + soft zoom animation
    private void animateEditMode(boolean enteringEdit) {
        int highlightColor = Color.parseColor("#FFF0F5"); // light pink
        int normalColor = Color.WHITE;

        ColorStateList colorStateList =
                ColorStateList.valueOf(enteringEdit ? highlightColor : normalColor);

        etFullName.setBackgroundTintList(colorStateList);
        etStudentId.setBackgroundTintList(colorStateList);

        float scale = enteringEdit ? 1.03f : 1.0f;

        etFullName.animate().scaleX(scale).scaleY(scale).setDuration(150).start();
        etStudentId.animate().scaleX(scale).scaleY(scale).setDuration(150).start();
        imgProfile.animate().scaleX(scale).scaleY(scale).setDuration(150).start();
    }

    // 👤 Profile picture click (camera + gallery)
    private void setupProfileImageClick() {
        imgProfile.setOnClickListener(v -> {
            if (!isEditing) {
                Toast.makeText(this, "Tap Edit first to change your profile picture.", Toast.LENGTH_SHORT).show();
                return;
            }

            String[] options = {"Take Photo", "Choose from Gallery", "Cancel"};
            new AlertDialog.Builder(this)
                    .setTitle("Change Profile Picture")
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            openCamera();
                        } else if (which == 1) {
                            openGallery();
                        } else {
                            dialog.dismiss();
                        }
                    })
                    .show();
        });
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraLauncher.launch(intent);
    }

    private void handleGalleryResult(ActivityResult result) {
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
            Uri imageUri = result.getData().getData();
            if (imageUri != null) {
                startCrop(imageUri);
            }
        }
    }

    private void handleCameraResult(ActivityResult result) {
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
            Bundle extras = result.getData().getExtras();
            Bitmap bitmap = extras != null ? (Bitmap) extras.get("data") : null;
            if (bitmap != null) {
                Uri imageUri = getImageUriFromBitmap(this, bitmap);
                if (imageUri != null) {
                    startCrop(imageUri);
                }
            }
        }
    }

    // Convert Bitmap to Uri (for camera thumbnail) so UCrop can use it
    private Uri getImageUriFromBitmap(Context context, Bitmap bitmap) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, bytes);
        String path = MediaStore.Images.Media.insertImage(
                context.getContentResolver(),
                bitmap,
                "profile_temp",
                null
        );
        return path != null ? Uri.parse(path) : null;
    }

    // ⭐ Start UCrop with circle crop (Facebook-style)
    private void startCrop(Uri sourceUri) {
        if (sourceUri == null) return;

        Uri destinationUri = Uri.fromFile(
                new File(getCacheDir(), "cropped_" + System.currentTimeMillis() + ".jpg")
        );

        UCrop.Options options = new UCrop.Options();
        // Circle mask
        options.setCircleDimmedLayer(true);
        options.setShowCropFrame(false);
        options.setShowCropGrid(false);
        options.setCompressionQuality(90);
        // You still get zoom & reposition (pinch + drag), like Facebook
        options.withMaxResultSize(800, 800);

        UCrop.of(sourceUri, destinationUri)
                .withAspectRatio(1, 1)
                .withOptions(options)
                .start(ProfileActivity.this);
    }

    // Receive cropped result from UCrop
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == UCrop.REQUEST_CROP && resultCode == RESULT_OK) {
            final Uri resultUri = UCrop.getOutput(data);
            if (resultUri != null) {
                Glide.with(this)
                        .load(resultUri)
                        .circleCrop()   // ⭐ Display as perfect circle
                        .into(imgProfile);

                // 🔥 Save ONLY locally (SharedPreferences), no Firebase Storage
                saveProfileImageLocally(resultUri);
            }
        } else if (requestCode == UCrop.REQUEST_CROP && resultCode == UCrop.RESULT_ERROR) {
            final Throwable cropError = UCrop.getError(data);
            Toast.makeText(this, "Crop error: " +
                    (cropError != null ? cropError.getMessage() : ""), Toast.LENGTH_SHORT).show();
        }
    }

    // ✅ Save image URI locally per user
    private void saveProfileImageLocally(Uri imageUri) {
        if (currentUser == null || imageUri == null) return;

        editor.putString("profileImageUri_" + currentUser.getUid(), imageUri.toString());
        editor.apply();

        Toast.makeText(this, "Profile picture saved on this device.", Toast.LENGTH_SHORT).show();
    }

    private void showLoading(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    private void setupBudgetButton() {
        btnUpdateBudget.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, AllowanceSetupActivity.class);
            startActivity(intent);
        });
    }

    private void setupAccountButtons() {
        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(ProfileActivity.this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Yes", (d, w) -> {
                        FirebaseAuth.getInstance().signOut();

                        Intent i = new Intent(ProfileActivity.this, LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnDeleteAccount.setOnClickListener(v -> {
            new AlertDialog.Builder(ProfileActivity.this)
                    .setTitle("Delete Account")
                    .setMessage("This action cannot be undone. Continue?")
                    .setPositiveButton("Delete", (d, w) -> deleteAccount())
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    // Delete account from Firestore + Firebase Auth
    private void deleteAccount() {
        if (currentUser == null) return;

        db.collection("users").document(currentUser.getUid()).delete();
        currentUser.delete();

        Toast.makeText(ProfileActivity.this, "Account deleted.", Toast.LENGTH_SHORT).show();

        Intent i = new Intent(ProfileActivity.this, SignupActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
    }
    private void loadProfileStatsCards() {

        // 🌸 1. REMAINING BUDGET
        String userId = "guest";
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        }

        SharedPreferences aPrefs = getSharedPreferences(ALLOWANCE_PREFS + "_" + userId, MODE_PRIVATE);
        SharedPreferences sPrefs = getSharedPreferences(SAVINGS_PREFS + "_" + userId, MODE_PRIVATE);

        float allowance = aPrefs.getFloat("allowance", 0f);
        float spentToday = aPrefs.getFloat("spentToday", 0f);
        float remaining = allowance - spentToday;

        if (tvRemainingBudget != null) {
            tvRemainingBudget.setText("₱" + String.format("%.2f", remaining));

            if (remaining >= 0) {
                tvRemainingBudget.setTextColor(Color.parseColor("#000000"));
            } else {
                tvRemainingBudget.setTextColor(Color.parseColor("#E53935"));
            }
        }

        // 🌸 2. TOTAL SAVED

        String json = sPrefs.getString("GOALS_JSON", "[]");

        double totalSaved = 0;

        try {
            org.json.JSONArray arr = new org.json.JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject goal = arr.getJSONObject(i);
                totalSaved += goal.optDouble("saved", 0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (tvTotalSaved != null) {
            tvTotalSaved.setText("₱" + String.format("%.2f", totalSaved));
        }
    }

    private void setupBottomNavigation() {

        findViewById(R.id.navHome).setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class))
        );

        findViewById(R.id.navAdd).setOnClickListener(v ->
                startActivity(new Intent(this, AddExpenseActivity.class))
        );

        findViewById(R.id.navBudget).setOnClickListener(v ->
                startActivity(new Intent(this, AllowanceSetupActivity.class))
        );

        findViewById(R.id.navGoal).setOnClickListener(v ->
                startActivity(new Intent(this, SavingsGoalsActivity.class))
        );

        findViewById(R.id.navHistory).setOnClickListener(v ->
                startActivity(new Intent(this, TransactionHistoryActivity.class))
        );

        findViewById(R.id.navAI).setOnClickListener(v ->
                startActivity(new Intent(this, AiInsightsActivity.class))
        );


    }
}
