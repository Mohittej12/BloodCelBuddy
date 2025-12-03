package com.example.bloodcelbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final String TAG = "ForgotPasswordActivity";
    private static final String FORGOT_PASSWORD_URL = "http://180.235.121.253:8004/forgot_password";

    private EditText edtEmail;
    private Button btnSendOTP;
    private ProgressBar progressBar;
    private TextView txtStatus, txtBackToLogin;
    private ImageButton btnBack;
    private View preloader, mainContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        initViews();
        setupPreloader();
        setupClickListeners();
    }

    private void initViews() {
        preloader = findViewById(R.id.preloader);
        mainContent = findViewById(R.id.mainContent);
        edtEmail = findViewById(R.id.edtEmail);
        btnSendOTP = findViewById(R.id.btnSendOTP);
        progressBar = findViewById(R.id.progressBar);
        txtStatus = findViewById(R.id.txtStatus);
        txtBackToLogin = findViewById(R.id.txtBackToLogin);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupPreloader() {
        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }, 1500);
    }

    private void setupClickListeners() {
        btnSendOTP.setOnClickListener(v -> {
            String email = edtEmail.getText().toString().trim();
            if (validateEmail(email)) {
                sendOTP(email);
            }
        });

        btnBack.setOnClickListener(v -> finish());

        txtBackToLogin.setOnClickListener(v -> {
            finish();
        });
    }

    private boolean validateEmail(String email) {
        if (TextUtils.isEmpty(email)) {
            showError("Please enter your email address");
            edtEmail.requestFocus();
            return false;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Please enter a valid email address");
            edtEmail.requestFocus();
            return false;
        }

        return true;
    }

    private void sendOTP(String email) {
        setLoading(true);
        hideStatus();

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(FORGOT_PASSWORD_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);

                // Send request body
                JSONObject body = new JSONObject();
                body.put("email", email.toLowerCase());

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
                        showSuccess(message);
                        // Navigate to OTP verification screen
                        new Handler().postDelayed(() -> {
                            Intent intent = new Intent(ForgotPasswordActivity.this,
                                    OTPVerificationActivity.class);
                            intent.putExtra("EMAIL", email.toLowerCase());
                            startActivity(intent);
                        }, 1000);
                    } else {
                        showError(message);
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "sendOTP error", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Network error: " + e.getMessage());
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void setLoading(boolean loading) {
        btnSendOTP.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSendOTP.setText(loading ? "Sending..." : "Send OTP");
    }

    private void showError(String message) {
        txtStatus.setVisibility(View.VISIBLE);
        txtStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        txtStatus.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
}
