package com.example.bloodcelbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ResetPasswordActivity extends AppCompatActivity {

    private static final String TAG = "ResetPasswordActivity";
    private static final String RESET_PASSWORD_URL = "http://180.235.121.253:8004/reset_password";

    private EditText edtNewPassword, edtConfirmPassword;
    private Button btnResetPassword;
    private ProgressBar progressBar;
    private TextView txtStatus;
    private TextView txtReq8Chars, txtReqNumber, txtReqUppercase, txtReqSpecial;
    private View preloader, mainContent;

    private String email;
    private String resetToken;

    // Colors for requirement indicators
    private int colorMet;
    private int colorNotMet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        // Get data from intent
        email = getIntent().getStringExtra("EMAIL");
        resetToken = getIntent().getStringExtra("RESET_TOKEN");

        if (email == null || resetToken == null) {
            Toast.makeText(this, "Error: Invalid session", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        colorMet = getResources().getColor(android.R.color.holo_green_dark);
        colorNotMet = getResources().getColor(android.R.color.darker_gray);

        initViews();
        setupPreloader();
        setupPasswordValidation();
        setupClickListeners();
    }

    private void initViews() {
        preloader = findViewById(R.id.preloader);
        mainContent = findViewById(R.id.mainContent);
        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnResetPassword = findViewById(R.id.btnResetPassword);
        progressBar = findViewById(R.id.progressBar);
        txtStatus = findViewById(R.id.txtStatus);

        txtReq8Chars = findViewById(R.id.txtReq8Chars);
        txtReqNumber = findViewById(R.id.txtReqNumber);
        txtReqUppercase = findViewById(R.id.txtReqUppercase);
        txtReqSpecial = findViewById(R.id.txtReqSpecial);
    }

    private void setupPreloader() {
        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }, 1500);
    }

    private void setupPasswordValidation() {
        edtNewPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validatePasswordRequirements(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void validatePasswordRequirements(String password) {
        // Check length
        boolean has8Chars = password.length() >= 8;
        txtReq8Chars.setTextColor(has8Chars ? colorMet : colorNotMet);

        // Check for number
        boolean hasNumber = password.matches(".*[0-9].*");
        txtReqNumber.setTextColor(hasNumber ? colorMet : colorNotMet);

        // Check for uppercase
        boolean hasUppercase = password.matches(".*[A-Z].*");
        txtReqUppercase.setTextColor(hasUppercase ? colorMet : colorNotMet);

        // Check for special character
        boolean hasSpecial = password.matches(".*[@#$%^&+=!].*");
        txtReqSpecial.setTextColor(hasSpecial ? colorMet : colorNotMet);
    }

    private void setupClickListeners() {
        btnResetPassword.setOnClickListener(v -> {
            String newPassword = edtNewPassword.getText().toString();
            String confirmPassword = edtConfirmPassword.getText().toString();

            if (validatePasswords(newPassword, confirmPassword)) {
                resetPassword(newPassword);
            }
        });
    }

    private boolean validatePasswords(String newPassword, String confirmPassword) {
        hideStatus();

        if (TextUtils.isEmpty(newPassword)) {
            showError("Please enter a new password");
            edtNewPassword.requestFocus();
            return false;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            showError("Please confirm your password");
            edtConfirmPassword.requestFocus();
            return false;
        }

        if (!newPassword.equals(confirmPassword)) {
            showError("Passwords do not match");
            edtConfirmPassword.requestFocus();
            return false;
        }

        // Validate password strength
        if (!isValidPassword(newPassword)) {
            showError("Password does not meet the requirements");
            edtNewPassword.requestFocus();
            return false;
        }

        return true;
    }

    private boolean isValidPassword(String password) {
        // Must have at least 8 characters, one digit, one uppercase, one special character
        String passwordPattern = "^(?=.*[0-9])(?=.*[A-Z])(?=.*[@#$%^&+=!]).{8,}$";
        return password.matches(passwordPattern);
    }

    private void resetPassword(String newPassword) {
        setLoading(true);
        hideStatus();

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(RESET_PASSWORD_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("reset_token", resetToken);
                body.put("new_password", newPassword);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int responseCode = conn.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(
                        responseCode >= 200 && responseCode < 300 ?
                                conn.getInputStream() : conn.getErrorStream(),
                        StandardCharsets.UTF_8));

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
                br.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                boolean success = jsonResponse.optBoolean("success", false);
                String message = jsonResponse.optString("message", "An error occurred");

                Log.d(TAG, "Response: " + responseCode + " - " + response);

                runOnUiThread(() -> {
                    setLoading(false);

                    if (success) {
                        showSuccessDialog(message);
                    } else {
                        showError(message);
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "resetPassword error", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Network error: " + e.getMessage());
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void showSuccessDialog(String message) {
        new AlertDialog.Builder(this)
                .setTitle("Success")
                .setMessage(message)
                .setPositiveButton("Go to Login", (dialog, which) -> {
                    // Navigate to login screen and clear backstack
                    Intent intent = new Intent(ResetPasswordActivity.this, ThirdActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void setLoading(boolean loading) {
        btnResetPassword.setEnabled(!loading);
        edtNewPassword.setEnabled(!loading);
        edtConfirmPassword.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnResetPassword.setText(loading ? "Resetting..." : "Reset Password");
    }

    private void showError(String message) {
        txtStatus.setVisibility(View.VISIBLE);
        txtStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        txtStatus.setText(message);
    }

    private void showSuccess(String message) {
        txtStatus.setVisibility(View.VISIBLE);
        txtStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        txtStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void hideStatus() {
        txtStatus.setVisibility(View.GONE);
    }

    @Override
    public void onBackPressed() {
        // Show confirmation dialog
        new AlertDialog.Builder(this)
                .setTitle("Cancel Password Reset?")
                .setMessage("Are you sure you want to cancel? You will need to request a new OTP to reset your password.")
                .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                    Intent intent = new Intent(ResetPasswordActivity.this, ThirdActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("No, Continue", null)
                .show();
    }
}
