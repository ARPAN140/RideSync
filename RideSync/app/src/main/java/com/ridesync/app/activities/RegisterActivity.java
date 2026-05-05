package com.ridesync.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.ridesync.app.R;
import com.ridesync.app.models.User;
import com.ridesync.app.utils.FirebaseHelper;

/**
 * Registration screen activity.
 * Creates a new Firebase Auth user and stores profile data in Firestore.
 * Enforces college email domain restriction.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPhone, etPassword, etBranch, etYear;
    private TextInputLayout tilName, tilEmail, tilPhone, tilPassword;
    private MaterialButton btnRegister;
    private ProgressBar progressBar;
    private TextView tvLoginLink;

    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        firebaseHelper = FirebaseHelper.getInstance();
        initViews();
        setupListeners();
    }

    private void initViews() {
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        etBranch = findViewById(R.id.et_branch);
        etYear = findViewById(R.id.et_year);

        tilName = findViewById(R.id.til_name);
        tilEmail = findViewById(R.id.til_email);
        tilPhone = findViewById(R.id.til_phone);
        tilPassword = findViewById(R.id.til_password);

        btnRegister = findViewById(R.id.btn_register);
        progressBar = findViewById(R.id.progress_bar);
        tvLoginLink = findViewById(R.id.tv_login_link);
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> attemptRegister());

        tvLoginLink.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void attemptRegister() {
        // Clear errors
        tilName.setError(null);
        tilEmail.setError(null);
        tilPhone.setError(null);
        tilPassword.setError(null);

        String name = getText(etName);
        String email = getText(etEmail);
        String phone = getText(etPhone);
        String password = getText(etPassword);
        String branch = getText(etBranch);
        String year = getText(etYear);

        // Validate required fields
        if (TextUtils.isEmpty(name)) {
            tilName.setError(getString(R.string.empty_field_error));
            etName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.empty_field_error));
            etEmail.requestFocus();
            return;
        }

        if (!firebaseHelper.isValidCollegeEmail(email)) {
            tilEmail.setError(getString(R.string.email_domain_error));
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError(getString(R.string.phone_error));
            etPhone.requestFocus();
            return;
        }

        if (phone.length() < 10) {
            tilPhone.setError(getString(R.string.phone_error));
            etPhone.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.empty_field_error));
            etPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.password_short_error));
            etPassword.requestFocus();
            return;
        }

        // Show loading
        setLoading(true);

        // Create Firebase Auth user
        firebaseHelper.getAuth().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Save profile to Firestore
                        String userId = firebaseHelper.getCurrentUserId();
                        if (userId != null) {
                            User user = new User(name, email, phone, branch, year);
                            firebaseHelper.saveUserProfile(userId, user)
                                    .addOnCompleteListener(profileTask -> {
                                        setLoading(false);
                                        if (profileTask.isSuccessful()) {
                                            Toast.makeText(RegisterActivity.this,
                                                    "Account created successfully! 🎉",
                                                    Toast.LENGTH_SHORT).show();
                                            navigateToMain();
                                        } else {
                                            Toast.makeText(RegisterActivity.this,
                                                    getString(R.string.error_generic),
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    });
                        }
                    } else {
                        setLoading(false);
                        String errorMsg = task.getException() != null
                                ? task.getException().getMessage()
                                : getString(R.string.error_generic);
                        Toast.makeText(RegisterActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
        btnRegister.setText(loading ? getString(R.string.registering) : getString(R.string.register));
    }

    private void navigateToMain() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
