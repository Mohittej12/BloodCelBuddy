package com.example.bloodcelbuddy;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedWriter;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class ClinicalWBCReportActivity extends AppCompatActivity {

    TextView tvTitle, tvTestingReport, tvInterpretation, tvFooter;
    Button btnDownload;
    TableLayout tableLayout;
    View preloader, mainContent;

    private static final String SAVE_API_URL = "http://180.235.121.253:8004/save_analysis";

    private String testingId, email;
    private int neutrophils, monocytes, eosinophils, basophils, lymphocytes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clinical_wbc_report);

        preloader = findViewById(R.id.preloader);
        mainContent = findViewById(R.id.mainContent);
        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }, 2000);

        tvTitle = findViewById(R.id.tvTitle);
        tvTestingReport = findViewById(R.id.tvTestingReport);
        tvInterpretation = findViewById(R.id.tvInterpretation);
        tvFooter = findViewById(R.id.tvFooter);
        btnDownload = findViewById(R.id.btnDownload);
        tableLayout = findViewById(R.id.tableLayout);

        // ✅ Receive data from previous (AI analysis) activity
        Intent intent = getIntent();
        testingId = intent.getStringExtra("testingId"); // same ID passed from AI analysis
        email = intent.getStringExtra("email");
        neutrophils = intent.getIntExtra("neutrophils", 0);
        monocytes = intent.getIntExtra("monocytes", 0);
        eosinophils = intent.getIntExtra("eosinophils", 0);
        basophils = intent.getIntExtra("basophils", 0);
        lymphocytes = intent.getIntExtra("lymphocytes", 0);

        int total = neutrophils + monocytes + eosinophils + basophils + lymphocytes;

        // ✅ Show testing ID (same from AI analysis)
        tvTestingReport.setText("TESTING REPORT\nTesting ID: " + testingId);

        addRow("Neutrophils", neutrophils, total);
        addRow("Monocytes", monocytes, total);
        addRow("Eosinophils", eosinophils, total);
        addRow("Basophils", basophils, total);
        addRow("Lymphocytes", lymphocytes, total);

        // ✅ Save data to backend with same testing ID
        saveToBackend(testingId, email, neutrophils, monocytes, eosinophils, basophils, lymphocytes);

        // ✅ Pass same testing ID to PDF download activity
        btnDownload.setOnClickListener(v -> {
            Intent pdfIntent = new Intent(ClinicalWBCReportActivity.this, DownloadReportActivity.class);
            pdfIntent.putExtra("testingId", testingId);
            pdfIntent.putExtra("email", email);
            pdfIntent.putExtra("neutrophils", neutrophils);
            pdfIntent.putExtra("monocytes", monocytes);
            pdfIntent.putExtra("eosinophils", eosinophils);
            pdfIntent.putExtra("basophils", basophils);
            pdfIntent.putExtra("lymphocytes", lymphocytes);
            startActivity(pdfIntent);
        });
    }

    private void addRow(String cellType, int count, int total) {
        TableRow row = new TableRow(this);
        TextView type = new TextView(this);
        TextView countView = new TextView(this);
        TextView percent = new TextView(this);

        type.setText(cellType);
        countView.setText(String.valueOf(count));
        percent.setText(total > 0 ? (count * 100 / total) + "%" : "0%");

        // Style: Bold text and black color
        type.setTypeface(null, android.graphics.Typeface.BOLD);
        countView.setTypeface(null, android.graphics.Typeface.BOLD);
        percent.setTypeface(null, android.graphics.Typeface.BOLD);
        
        type.setTextColor(android.graphics.Color.BLACK);
        countView.setTextColor(android.graphics.Color.BLACK);
        percent.setTextColor(android.graphics.Color.BLACK);

        int pad = 8;
        type.setPadding(pad, pad, pad, pad);
        countView.setPadding(pad, pad, pad, pad);
        percent.setPadding(pad, pad, pad, pad);

        row.addView(type);
        row.addView(countView);
        row.addView(percent);
        tableLayout.addView(row);
    }

    private void saveToBackend(String testingId, String email, int n, int m, int e, int b, int l) {
        Executors.newSingleThreadExecutor().execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(SAVE_API_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                JSONObject json = new JSONObject();
                json.put("testing_id", testingId);
                json.put("email", email);
                json.put("neutrophils", n);
                json.put("monocytes", m);
                json.put("eosinophils", e);
                json.put("basophils", b);
                json.put("lymphocytes", l);

                OutputStream os = conn.getOutputStream();
                BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8));
                writer.write(json.toString());
                writer.flush();
                writer.close();
                os.close();

                int response = conn.getResponseCode();
                runOnUiThread(() -> {
                    if (response == HttpURLConnection.HTTP_OK)
                        Toast.makeText(this, "✅ Data saved in backend", Toast.LENGTH_SHORT).show();
                    else
                        Toast.makeText(this, "⚠️ Failed to save data (" + response + ")", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception ex) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Offline model running", Toast.LENGTH_SHORT).show());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}
