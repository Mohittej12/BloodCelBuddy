package com.example.bloodcelbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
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
import java.util.Locale;

public class OTPVerificationActivity extends AppCompatActivity {

    private static final String TAG = "OTPVerificationActivity";
    private static final String VERIFY_OTP_URL = "http://180.235.121.253:8004/verify_otp";
    private static final String RESEND_OTP_URL = "http://180.235.121.253:8004/resend_otp";
    private static final long OTP_TIMER_DURATION = 300000; // 5 minutes in milliseconds

    private EditText[] otpFields;
    private Button btnVerifyOTP;
    private ProgressBar progressBar;
    private TextView txtStatus, txtTimer, txtResendOTP, txtEmailDisplay;
    private ImageButton btnBack;
    private View preloader, mainContent;

    private String email;
    private CountDownTimer countDownTimer;
    private boolean canResend = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        // Get email from intent
        email = getIntent().getStringExtra("EMAIL");
        if (email == null || email.isEmpty()) {
            Toast.makeText(this, "Error: Email not provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupPreloader();
        setupOTPFields();
        setupClickListeners();
        startTimer();

        // Display masked email
        txtEmailDisplay.setText(maskEmail(email));
    }

    private void initViews() {
        preloader = findViewById(R.id.preloader);
        mainContent = findViewById(R.id.mainContent);

        otpFields = new EditText[6];
        otpFields[0] = findViewById(R.id.edtOTP1);
        otpFields[1] = findViewById(R.id.edtOTP2);
        otpFields[2] = findViewById(R.id.edtOTP3);
        otpFields[3] = findViewById(R.id.edtOTP4);
        otpFields[4] = findViewById(R.id.edtOTP5);
        otpFields[5] = findViewById(R.id.edtOTP6);

        btnVerifyOTP = findViewById(R.id.btnVerifyOTP);
        progressBar = findViewById(R.id.progressBar);
        txtStatus = findViewById(R.id.txtStatus);
        txtTimer = findViewById(R.id.txtTimer);
        txtResendOTP = findViewById(R.id.txtResendOTP);
        txtEmailDisplay = findViewById(R.id.txtEmailDisplay);
        btnBack = findViewById(R.id.btnBack);
    }

    private void setupPreloader() {
        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
            otpFields[0].requestFocus();
        }, 1500);
    }

    private void setupOTPFields() {
        for (int i = 0; i < otpFields.length; i++) {
            final int index = i;

            otpFields[i].addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1 && index < otpFields.length - 1) {
                        // Move to next field
                        otpFields[index + 1].requestFocus();
                    } else if (s.length() == 0 && index > 0) {
                        // This case is handled by key listener
                    }

                    // Check if all fields are filled
                    checkAllFieldsFilled();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });

            // Handle backspace for moving to previous field
            otpFields[i].setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_DEL &&
                        event.getAction() == KeyEvent.ACTION_DOWN &&
                        otpFields[index].getText().toString().isEmpty() &&
                        index > 0) {
                    otpFields[index - 1].requestFocus();
                    otpFields[index - 1].setText("");
                    return true;
                }
                return false;
            });
        }
    }

    private void checkAllFieldsFilled() {
        boolean allFilled = true;
        for (EditText field : otpFields) {
            if (field.getText().toString().isEmpty()) {
                allFilled = false;
                break;
            }
        }
        btnVerifyOTP.setEnabled(allFilled);
    }

    private void setupClickListeners() {
        btnVerifyOTP.setOnClickListener(v -> {
            String otp = getOTP();
            if (otp.length() == 6) {
                verifyOTP(otp);
            } else {
                showError("Please enter the complete 6-digit OTP");
            }
        });

        btnBack.setOnClickListener(v -> finish());

        txtResendOTP.setOnClickListener(v -> {
            if (canResend) {
                resendOTP();
            } else {
                Toast.makeText(this, "Please wait for the timer to expire",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String getOTP() {
        StringBuilder otp = new StringBuilder();
        for (EditText field : otpFields) {
            otp.append(field.getText().toString());
        }
        return otp.toString();
    }

    private void clearOTPFields() {
        for (EditText field : otpFields) {
            field.setText("");
        }
        otpFields[0].requestFocus();
    }

    private void startTimer() {
        canResend = false;
        txtResendOTP.setAlpha(0.5f);

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        countDownTimer = new CountDownTimer(OTP_TIMER_DURATION, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = millisUntilFinished / 60000;
                long seconds = (millisUntilFinished % 60000) / 1000;
                txtTimer.setText(String.format(Locale.getDefault(),
                        "OTP expires in %02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                txtTimer.setText("OTP expired");
                txtTimer.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                canResend = true;
                txtResendOTP.setAlpha(1.0f);
            }
        }.start();
    }

    private void verifyOTP(String otp) {
        setLoading(true);
        hideStatus();

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(VERIFY_OTP_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("otp", otp);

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
                String resetToken = jsonResponse.optString("reset_token", "");

                Log.d(TAG, "Response: " + responseCode + " - " + response);

                runOnUiThread(() -> {
                    setLoading(false);

                    if (success && !resetToken.isEmpty()) {
                        showSuccess(message);
                        // Cancel timer
                        if (countDownTimer != null) {
                            countDownTimer.cancel();
                        }
                        // Navigate to reset password screen
                        new Handler().postDelayed(() -> {
                            Intent intent = new Intent(OTPVerificationActivity.this,
                                    ResetPasswordActivity.class);
                            intent.putExtra("EMAIL", email);
                            intent.putExtra("RESET_TOKEN", resetToken);
                            startActivity(intent);
                            finish();
                        }, 1000);
                    } else {
                        showError(message);
                        // Clear OTP fields on error
                        clearOTPFields();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "verifyOTP error", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Network error: " + e.getMessage());
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void resendOTP() {
        setLoading(true);
        hideStatus();

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(RESEND_OTP_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);

                JSONObject body = new JSONObject();
                body.put("email", email);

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

                runOnUiThread(() -> {
                    setLoading(false);

                    if (success) {
                        showSuccess(message);
                        clearOTPFields();
                        startTimer();
                        txtTimer.setTextColor(getResources().getColor(android.R.color.holo_purple));
                    } else {
                        showError(message);
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "resendOTP error", e);
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Network error: " + e.getMessage());
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return email;

        String[] parts = email.split("@");
        String name = parts[0];
        String domain = parts[1];

        if (name.length() <= 2) {
            return name.charAt(0) + "***@" + domain;
        }

        return name.charAt(0) + "***" + name.charAt(name.length() - 1) + "@" + domain;
    }

    private void setLoading(boolean loading) {
        btnVerifyOTP.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnVerifyOTP.setText(loading ? "Verifying..." : "Verify OTP");

        for (EditText field : otpFields) {
            field.setEnabled(!loading);
        }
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
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
