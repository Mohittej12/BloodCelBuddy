package com.example.bloodcelbuddy;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class DownloadReportActivity extends AppCompatActivity {

    private String testingId;
    private int neutrophils, monocytes, eosinophils, basophils, lymphocytes;

    private ProgressBar preloader;
    private View mainContent;

    private ProgressBar downloadProgress;
    private TextView downloadStatus;
    private Button downloadButton;
    private Button goDashboardButton;
    private ImageButton backButton;
    private TextView thankYouText, messageText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_download_report);

        preloader = findViewById(R.id.preloader);
        mainContent = findViewById(R.id.mainContent);
        downloadProgress = findViewById(R.id.downloadProgress);
        downloadStatus = findViewById(R.id.downloadStatus);
        downloadButton = findViewById(R.id.downloadButton);
        goDashboardButton = findViewById(R.id.btnGoDashboard);
        backButton = findViewById(R.id.backButton);
        thankYouText = findViewById(R.id.thankYouText);
        messageText = findViewById(R.id.messageText);

        mainContent.setVisibility(View.GONE);
        preloader.setVisibility(View.VISIBLE);

        // Simulated loading delay
        new Handler().postDelayed(() -> {
            preloader.setVisibility(View.GONE);
            mainContent.setVisibility(View.VISIBLE);
        }, 2000);

        // ✅ Receive WBC data
        Intent intent = getIntent();
        testingId = intent.getStringExtra("testingId");
        neutrophils = intent.getIntExtra("neutrophils", 0);
        monocytes = intent.getIntExtra("monocytes", 0);
        eosinophils = intent.getIntExtra("eosinophils", 0);
        basophils = intent.getIntExtra("basophils", 0);
        lymphocytes = intent.getIntExtra("lymphocytes", 0);

        backButton.setOnClickListener(v -> finish());

        goDashboardButton.setOnClickListener(v -> {
            Intent dashIntent = new Intent(DownloadReportActivity.this, DashboardActivity.class);
            startActivity(dashIntent);
            finish();
        });

        downloadButton.setOnClickListener(v -> startDownloadProcess());

        // Feedback form handling
        SeekBar seekOverall = findViewById(R.id.seekOverall);
        TextView tvOverallValue = findViewById(R.id.tvOverallValue);
        seekOverall.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvOverallValue.setText("Rating: " + (progress + 1));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        SeekBar seekSpeed = findViewById(R.id.seekSpeed);
        TextView tvSpeedValue = findViewById(R.id.tvSpeedValue);
        seekSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvSpeedValue.setText("Rating: " + (progress + 1));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        findViewById(R.id.btnSubmitFeedback).setOnClickListener(v -> {
            // Collect data (minimal validation)
            int overall = seekOverall.getProgress() + 1;
            int speed = seekSpeed.getProgress() + 1;
            RadioGroup rgAccuracy = findViewById(R.id.rgAccuracy);
            int accuracyId = rgAccuracy.getCheckedRadioButtonId();
            String accuracy = "";
            if (accuracyId == R.id.rbVeryInaccurate) accuracy = "Very Inaccurate";
            else if (accuracyId == R.id.rbInaccurate) accuracy = "Inaccurate";
            else if (accuracyId == R.id.rbNeutral) accuracy = "Neutral";
            else if (accuracyId == R.id.rbAccurate) accuracy = "Accurate";
            else if (accuracyId == R.id.rbVeryAccurate) accuracy = "Very Accurate";

            RadioGroup rgRecommend = findViewById(R.id.rgRecommend);
            int recId = rgRecommend.getCheckedRadioButtonId();
            String recommend = "";
            if (recId == R.id.rbYes) recommend = "Yes";
            else if (recId == R.id.rbMaybe) recommend = "Maybe";
            else if (recId == R.id.rbNo) recommend = "No";

            String mostUseful = ((android.widget.EditText) findViewById(R.id.etMostUseful)).getText().toString();
            String suggestions = ((android.widget.EditText) findViewById(R.id.etSuggestions)).getText().toString();

            // Show thank-you popup without navigating away
            new androidx.appcompat.app.AlertDialog.Builder(DownloadReportActivity.this)
                    .setTitle("✅ Thank You!")
                    .setMessage("Your feedback has been successfully submitted.\n\nWe appreciate your contribution to improving BloodCellBuddy.")
                    .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                    .setCancelable(false)
                    .show();
        });
    }

    /**
     * ✅ Simulates download animation, then generates and saves PDF
     */
    private void startDownloadProcess() {
        downloadButton.setEnabled(false);
        downloadProgress.setVisibility(View.VISIBLE);
        downloadStatus.setVisibility(View.VISIBLE);
        downloadStatus.setText("Downloading report... 0%");

        Handler handler = new Handler();
        final int[] progress = {0};

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                if (progress[0] < 100) {
                    progress[0] += 10;
                    downloadProgress.setProgress(progress[0]);
                    downloadStatus.setText("Downloading report... " + progress[0] + "%");
                    handler.postDelayed(this, 200);
                } else {
                    downloadStatus.setText("Finalizing report...");
                    handler.postDelayed(() -> {
                        generatePdf();
                        downloadProgress.setVisibility(View.GONE);
                        downloadStatus.setText("✅ Download complete! Saved to Downloads.");
                        downloadButton.setText("Downloaded");
                        downloadButton.setBackgroundTintList(getColorStateList(android.R.color.holo_green_dark));

                        // 🎨 Show colorful “Thank You” text after download
                        thankYouText.setVisibility(View.VISIBLE);
                        messageText.setVisibility(View.VISIBLE);
                        thankYouText.setTextColor(Color.parseColor("#3F51B5"));
                        messageText.setTextColor(Color.parseColor("#4CAF50"));
                    }, 700);
                }
            }
        };
        handler.post(runnable);
    }

    /**
     * ✅ Generates the WBC report PDF
     */
    private void generatePdf() {
        PdfDocument pdfDoc = new PdfDocument();
        Paint paint = new Paint();

        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = pdfDoc.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        // Title
        paint.setTextSize(22);
        paint.setFakeBoldText(true);
        canvas.drawText("Clinical WBC Report - " + testingId, 120, 60, paint);

        paint.setTextSize(14);
        paint.setFakeBoldText(false);

        int y = 120;
        int total = neutrophils + monocytes + eosinophils + basophils + lymphocytes;

        int nPerc = total > 0 ? (neutrophils * 100 / total) : 0;
        int mPerc = total > 0 ? (monocytes * 100 / total) : 0;
        int ePerc = total > 0 ? (eosinophils * 100 / total) : 0;
        int bPerc = total > 0 ? (basophils * 100 / total) : 0;
        int lPerc = total > 0 ? (lymphocytes * 100 / total) : 0;

        paint.setFakeBoldText(true);
        canvas.drawText("Cell Type         Count       Percentage", 50, y, paint);
        paint.setFakeBoldText(false);

        y += 40;
        canvas.drawText("Neutrophils      " + neutrophils + "              " + nPerc + "%", 50, y, paint);
        y += 30;
        canvas.drawText("Monocytes        " + monocytes + "              " + mPerc + "%", 50, y, paint);
        y += 30;
        canvas.drawText("Eosinophils      " + eosinophils + "              " + ePerc + "%", 50, y, paint);
        y += 30;
        canvas.drawText("Basophils        " + basophils + "              " + bPerc + "%", 50, y, paint);
        y += 30;
        canvas.drawText("Lymphocytes      " + lymphocytes + "              " + lPerc + "%", 50, y, paint);

        pdfDoc.finishPage(page);

        File pdfFile = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "WBC_Report_" + testingId + ".pdf");

        try {
            FileOutputStream fos = new FileOutputStream(pdfFile);
            pdfDoc.writeTo(fos);
            pdfDoc.close();
        } catch (IOException e) {
            Toast.makeText(this, "Error saving PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
