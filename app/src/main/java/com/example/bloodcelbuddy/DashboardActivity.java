package com.example.bloodcelbuddy;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class DashboardActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "USER_DATA";

    TextView tvWelcome;
    Button btnStartAnalysis;
    ImageButton btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        Toolbar toolbar = findViewById(R.id.dashboardToolbar);
        setSupportActionBar(toolbar);

        btnLogout = findViewById(R.id.btnLogout);
        btnStartAnalysis = findViewById(R.id.btnStartAnalysis);
        tvWelcome = findViewById(R.id.tvWelcome);

        View preloader = findViewById(R.id.preloader);
        View mainContent = findViewById(R.id.mainContent);

        // Preloader logic
        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }, 2000);

        // Getting email
        String email = getIntent().getStringExtra("EMAIL");
        if (email == null || email.isEmpty()) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            email = prefs.getString("EMAIL", "");
        }

        final String userEmail = email;

        if (userEmail != null && !userEmail.isEmpty()) {
            tvWelcome.setText("Welcome back, " + userEmail);
        } else {
            tvWelcome.setText("Welcome back,");
        }

        // Start Analysis
        btnStartAnalysis.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, AnalysisActivity.class);
            if (userEmail != null && !userEmail.isEmpty())
                intent.putExtra("EMAIL", userEmail);
            startActivity(intent); // Do not finish Dashboard
        });

        // Logout
        btnLogout.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().clear().apply();

            Intent intent = new Intent(DashboardActivity.this, ThirdActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
