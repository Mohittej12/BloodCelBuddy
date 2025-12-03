package com.example.bloodcelbuddy;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.UUID;

public class AnalysisActivity extends AppCompatActivity {

    Button btnManual, btnAI, btnGenerateReport;
    Button btnPlusNeutrophils, btnMinusNeutrophils;
    Button btnPlusMonocytes, btnMinusMonocytes;
    Button btnPlusEosinophils, btnMinusEosinophils;
    Button btnPlusBasophils, btnMinusBasophils;
    Button btnPlusLymphocytes, btnMinusLymphocytes;

    TextView tvNeutrophils, tvMonocytes, tvEosinophils, tvBasophils, tvLymphocytes;
    TextView tvSummary, tvTestingId;

    private SQLiteDatabase db;
    private static final String DATABASE_NAME = "BloodCelBuddy.db";
    private static final String TABLE_ANALYSIS = "analysis";
    private static final String TABLE_CREATE =
            "CREATE TABLE IF NOT EXISTS analysis (" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "testing_id TEXT UNIQUE, " +  // ✅ Unique ID to prevent duplicates
                    "email TEXT, " +
                    "neutrophils INTEGER, " +
                    "monocytes INTEGER, " +
                    "eosinophils INTEGER, " +
                    "basophils INTEGER, " +
                    "lymphocytes INTEGER, " +
                    "timestamp DATETIME DEFAULT CURRENT_TIMESTAMP);";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analysis);

        // Initialize SQLite Database
        try {
            db = openOrCreateDatabase(DATABASE_NAME, MODE_PRIVATE, null);
            db.execSQL(TABLE_CREATE);
        } catch (Exception e) {
            Toast.makeText(this, "Database error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        // Bind UI components
        btnManual = findViewById(R.id.btnManual);
        btnAI = findViewById(R.id.btnAI);
        btnGenerateReport = findViewById(R.id.btnGenerateReport);

        btnPlusNeutrophils = findViewById(R.id.btnPlusNeutrophils);
        btnMinusNeutrophils = findViewById(R.id.btnMinusNeutrophils);
        tvNeutrophils = findViewById(R.id.tvNeutrophils);

        btnPlusMonocytes = findViewById(R.id.btnPlusMonocytes);
        btnMinusMonocytes = findViewById(R.id.btnMinusMonocytes);
        tvMonocytes = findViewById(R.id.tvMonocytes);

        btnPlusEosinophils = findViewById(R.id.btnPlusEosinophils);
        btnMinusEosinophils = findViewById(R.id.btnMinusEosinophils);
        tvEosinophils = findViewById(R.id.tvEosinophils);

        btnPlusBasophils = findViewById(R.id.btnPlusBasophils);
        btnMinusBasophils = findViewById(R.id.btnMinusBasophils);
        tvBasophils = findViewById(R.id.tvBasophils);

        btnPlusLymphocytes = findViewById(R.id.btnPlusLymphocytes);
        btnMinusLymphocytes = findViewById(R.id.btnMinusLymphocytes);
        tvLymphocytes = findViewById(R.id.tvLymphocytes);

        tvSummary = findViewById(R.id.tvSummary);
        tvTestingId = findViewById(R.id.tvTestingId);

        // Initialize counters
        tvNeutrophils.setText("0");
        tvMonocytes.setText("0");
        tvEosinophils.setText("0");
        tvBasophils.setText("0");
        tvLymphocytes.setText("0");

        // Generate unique Testing ID
        final String finalTestingId = "TID-" + UUID.randomUUID().toString().substring(0, 8);
        tvTestingId.setText("Testing ID: " + finalTestingId);

        // Retrieve email from Intent
        String email = getIntent().getStringExtra("EMAIL");
        final String finalEmail = (email != null && !email.isEmpty()) ? email : "manual_user@example.com";

        // Counter setup
        setupCounter(btnPlusNeutrophils, btnMinusNeutrophils, tvNeutrophils);
        setupCounter(btnPlusMonocytes, btnMinusMonocytes, tvMonocytes);
        setupCounter(btnPlusEosinophils, btnMinusEosinophils, tvEosinophils);
        setupCounter(btnPlusBasophils, btnMinusBasophils, tvBasophils);
        setupCounter(btnPlusLymphocytes, btnMinusLymphocytes, tvLymphocytes);

        // ✅ Manual Generate Report button (stores once only)
        btnGenerateReport.setOnClickListener(v -> {
            btnGenerateReport.setEnabled(false); // Prevent double click
            try {
                int neutrophils = Integer.parseInt(tvNeutrophils.getText().toString());
                int monocytes = Integer.parseInt(tvMonocytes.getText().toString());
                int eosinophils = Integer.parseInt(tvEosinophils.getText().toString());
                int basophils = Integer.parseInt(tvBasophils.getText().toString());
                int lymphocytes = Integer.parseInt(tvLymphocytes.getText().toString());

                // Check if record already exists
                Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ANALYSIS + " WHERE testing_id=?", new String[]{finalTestingId});
                cursor.moveToFirst();
                int count = cursor.getInt(0);
                cursor.close();

                if (count == 0) {
                    ContentValues values = new ContentValues();
                    values.put("testing_id", finalTestingId);
                    values.put("email", finalEmail);
                    values.put("neutrophils", neutrophils);
                    values.put("monocytes", monocytes);
                    values.put("eosinophils", eosinophils);
                    values.put("basophils", basophils);
                    values.put("lymphocytes", lymphocytes);
                    db.insert(TABLE_ANALYSIS, null, values);
                }

                // Move to Report Activity
                Intent intent = new Intent(AnalysisActivity.this, ClinicalWBCReportActivity.class);
                intent.putExtra("testingId", finalTestingId);
                intent.putExtra("email", finalEmail);
                intent.putExtra("neutrophils", neutrophils);
                intent.putExtra("monocytes", monocytes);
                intent.putExtra("eosinophils", eosinophils);
                intent.putExtra("basophils", basophils);
                intent.putExtra("lymphocytes", lymphocytes);
                startActivity(intent);
                finish();

            } catch (Exception e) {
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                btnGenerateReport.setEnabled(true);
            }
        });

        // ✅ AI Image Analysis Button
        btnAI.setOnClickListener(v -> {
            Intent intent = new Intent(AnalysisActivity.this, AiImageAnalysisActivity.class);
            intent.putExtra("EMAIL", finalEmail);
            startActivity(intent);
        });
    }

    private void setupCounter(Button plus, Button minus, TextView display) {
        plus.setOnClickListener(v -> {
            int count = Integer.parseInt(display.getText().toString());
            display.setText(String.valueOf(count + 1));
            updateSummary();
        });
        minus.setOnClickListener(v -> {
            int count = Integer.parseInt(display.getText().toString());
            if (count > 0) count--;
            display.setText(String.valueOf(count));
            updateSummary();
        });
    }

    private void updateSummary() {
        try {
            int total = Integer.parseInt(tvNeutrophils.getText().toString())
                    + Integer.parseInt(tvMonocytes.getText().toString())
                    + Integer.parseInt(tvEosinophils.getText().toString())
                    + Integer.parseInt(tvBasophils.getText().toString())
                    + Integer.parseInt(tvLymphocytes.getText().toString());
            tvSummary.setText("Total: " + total);
        } catch (Exception e) {
            tvSummary.setText("Error calculating summary");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
