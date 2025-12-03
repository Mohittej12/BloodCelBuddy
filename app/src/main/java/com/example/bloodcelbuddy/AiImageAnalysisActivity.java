package com.example.bloodcelbuddy;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileInputStream;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.json.JSONException;
import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;

import okhttp3.RequestBody;

import okhttp3.Response;



public class AiImageAnalysisActivity extends AppCompatActivity {



    ImageView imageView;
    Button btnSelect, btnAnalyze;
    TextView txtResult, tvTestingIdAI;

    List<Uri> imageUris = new ArrayList<>();
    String testingIdAI;
    private static final String MODEL_FILENAME = "wbc_model.tflite";
    
    // Class order matching the model's output
    private static final String[] WBC_CLASSES = {"Basophil", "Monocyte", "Eosinophil", "Lymphocyte", "Neutrophil"};

    private final ActivityResultLauncher<String[]> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = true;
                for (Boolean b : result.values()) granted = granted && b;
                if (!granted)
                    Toast.makeText(this, "Storage permission is required", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Intent> pickImagesLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    imageUris.clear();
                    Intent data = result.getData();
                    if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count; i++)
                            imageUris.add(data.getClipData().getItemAt(i).getUri());
                    } else if (data.getData() != null) {
                        imageUris.add(data.getData());
                    }
                    displayFirstImage();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_image_analysis);

        imageView = findViewById(R.id.imageView);
        btnSelect = findViewById(R.id.btnSelect);
        btnAnalyze = findViewById(R.id.btnAnalyze);
        txtResult = findViewById(R.id.txtResult);
        tvTestingIdAI = findViewById(R.id.tvTestingIdAI);

        // Generate Testing ID
        testingIdAI = "TID-" + UUID.randomUUID().toString().substring(0, 8);
        tvTestingIdAI.setText("Testing ID: " + testingIdAI);

        // Ensure storage permissions
        if (!hasStoragePermission()) requestStoragePermission();

        // Button to select images
        btnSelect.setOnClickListener(v -> {
            // Show warning dialog before allowing user to pick images
            new androidx.appcompat.app.AlertDialog.Builder(AiImageAnalysisActivity.this)
                .setTitle("Upload Notice")
                .setMessage("Upload only blood - cell smear images and generate report! Non Blood - cell smear images are not supported!")
                .setNegativeButton("OK", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Proceed", (dialog, which) -> openGallery())
                .setCancelable(true)
                .show();
        });

        // Button to analyze images
        btnAnalyze.setOnClickListener(v -> {
            if (imageUris.isEmpty()) {
                Toast.makeText(this, "Select images first", Toast.LENGTH_SHORT).show();
                return;
            }

            File modelFile = getModelFile();
            if (modelFile != null && modelFile.exists()) {
                txtResult.setText("🔍 Analyzing image...");
                analyzeLocally(modelFile);
            } else {
                Toast.makeText(this, "Error: Model file not available", Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        else
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            storagePermissionLauncher.launch(new String[]{Manifest.permission.READ_MEDIA_IMAGES});
        else
            storagePermissionLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pickImagesLauncher.launch(intent);
    }

    private void displayFirstImage() {
        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUris.get(0));
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            imageView.setImageBitmap(bitmap);
            txtResult.setText("Ready to analyze.");
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to load images", Toast.LENGTH_SHORT).show();
        }
    }

    private File getModelFile() {
        File modelFile = new File(getFilesDir(), MODEL_FILENAME);
        Log.d(TAG, "Checking for model file at: " + modelFile.getAbsolutePath());
        
        try {
            // Try to load the model from assets first
            InputStream assetStream = null;
            try {
                assetStream = getAssets().open(MODEL_FILENAME);
                Log.d(TAG, "Found model in assets");
            } catch (IOException e) {
                Log.e(TAG, "Model not found in assets: " + e.getMessage());
                return null;
            }

            // Create a fresh copy of the model file
            if (modelFile.exists()) {
                boolean deleted = modelFile.delete();
                Log.d(TAG, "Deleted existing model file: " + deleted);
            }
            
            // Copy from assets to app files
            FileInputStream verifyStream = null;
            java.io.FileOutputStream fos = null;
            try {
                long expectedBytes = assetStream.available();
                Log.d(TAG, "Model size in assets: " + expectedBytes + " bytes");
                
                fos = new java.io.FileOutputStream(modelFile);
                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytes = 0;
                
                while ((bytesRead = assetStream.read(buffer)) != -1) {
                    fos.write(buffer, 0, bytesRead);
                    totalBytes += bytesRead;
                }
                
                fos.flush();
                Log.d(TAG, "Copied " + totalBytes + " bytes to " + modelFile.getAbsolutePath());
                
                // Verify the file was copied correctly
                if (!modelFile.exists() || modelFile.length() != expectedBytes) {
                    throw new IOException("Model file size mismatch. Expected: " + expectedBytes + ", Got: " + (modelFile.exists() ? modelFile.length() : 0));
                }
                
                // Verify it's a valid TFLite model
                verifyStream = new FileInputStream(modelFile);
                byte[] header = new byte[4];
                int headerBytes = verifyStream.read(header);
                
                if (headerBytes != 4 || header[0] != 0x1C || header[1] != 0x00 || header[2] != 0x00 || header[3] != 0x00) {
                    throw new IOException("Invalid TFLite model format");
                }
                
                Log.d(TAG, "Model file verified successfully");
                return modelFile;
                
            } finally {
                if (fos != null) try { fos.close(); } catch (IOException e) { /* ignore */ }
                if (verifyStream != null) try { verifyStream.close(); } catch (IOException e) { /* ignore */ }
                if (assetStream != null) try { assetStream.close(); } catch (IOException e) { /* ignore */ }
            }
            
        } catch (IOException e) {
            Log.e(TAG, "Failed to prepare model file: " + e.getMessage());
            e.printStackTrace();
            if (modelFile.exists()) {
                modelFile.delete();  // Clean up partial file
            }
            runOnUiThread(() -> Toast.makeText(this, 
                "Error preparing model: " + e.getMessage(), Toast.LENGTH_LONG).show());
            return null;
        }
    }

    /**
     * Unified method to handle navigation to results screen
     */
    private void navigateToResults(int neutrophils, int lymphocytes, int monocytes, int eosinophils, int basophils) {
        Intent intent = new Intent(AiImageAnalysisActivity.this, ClinicalWBCReportActivity.class);
        intent.putExtra("testingId", testingIdAI);
        // Pass percentages in model's output order (verified from MODEL_INFO.md):
        // [0]=Neutrophil, [1]=Lymphocyte, [2]=Monocyte, [3]=Eosinophil, [4]=Basophil
        intent.putExtra("neutrophils", neutrophils);  // Class 0
        intent.putExtra("lymphocytes", lymphocytes);  // Class 1
        intent.putExtra("monocytes", monocytes);      // Class 2
        intent.putExtra("eosinophils", eosinophils);  // Class 3
        intent.putExtra("basophils", basophils);      // Class 4

        startActivity(intent);
    }

    // ---------------- Local Analysis ----------------
    private static final String TAG = "WBC_Analysis";

    private void analyzeLocally(File modelFile) {
        if (modelFile == null || !modelFile.exists()) {
            Log.e(TAG, "Model file is null or does not exist");
            Toast.makeText(this, "Model file not available", Toast.LENGTH_LONG).show();
            return;
        }

        Interpreter interpreter = null;
        InputStream inputStream = null;
        Bitmap originalBitmap = null;
        Bitmap bitmap = null;
        try {
            Log.d(TAG, "Starting model initialization from: " + modelFile.getAbsolutePath());
            Log.d(TAG, "Model file exists: " + modelFile.exists());
            Log.d(TAG, "Model file size: " + modelFile.length() + " bytes");
            
            // Configure the interpreter with proper options
            Interpreter.Options options = new Interpreter.Options();
            options.setNumThreads(4); // Use multiple threads for faster inference
            options.setUseNNAPI(true); // Try to use Neural Network API if available
            
            interpreter = new Interpreter(modelFile, options);
            
            // Verify the model input/output tensors
            if (interpreter.getInputTensorCount() != 1 || interpreter.getOutputTensorCount() != 1) {
                throw new RuntimeException("Unexpected number of tensors. Inputs: " + 
                    interpreter.getInputTensorCount() + ", Outputs: " + interpreter.getOutputTensorCount());
            }
            
            Log.d(TAG, "TFLite interpreter created successfully with options:");

            // Check model input shape
            int[] inputShape = interpreter.getInputTensor(0).shape();
            Log.d(TAG, "Model input shape: " + Arrays.toString(inputShape));
            if (inputShape.length != 4 || inputShape[1] != 64 || inputShape[2] != 64 || inputShape[3] != 3) {
                throw new RuntimeException("Unexpected model input shape: " + Arrays.toString(inputShape));
            }

            // Load and process the image
            inputStream = getContentResolver().openInputStream(imageUris.get(0));
            Log.d(TAG, "Processing image from URI: " + imageUris.get(0));
            originalBitmap = BitmapFactory.decodeStream(inputStream);
            Log.d(TAG, "Original image size: " + originalBitmap.getWidth() + "x" + originalBitmap.getHeight());
            inputStream.close();

            // Preprocess image exactly like the server
            bitmap = Bitmap.createScaledBitmap(originalBitmap, 64, 64, true);
            originalBitmap.recycle();

            // Calculate area from original image (before resize)
            int originalArea = originalBitmap.getWidth() * originalBitmap.getHeight();
            Log.d(TAG, String.format("Original cell area: %d pixels", originalArea));

            float[][][][] input = new float[1][64][64][3];
            float[][] output = new float[1][5]; // 5 classes

            // Debug original pixel values before normalization
            int[] pixels = new int[64 * 64];
            bitmap.getPixels(pixels, 0, 64, 0, 0, 64, 64);
            Log.d(TAG, "Sample of raw pixel values before processing:");
            for (int i = 0; i < Math.min(5, pixels.length); i++) {
                Log.d(TAG, String.format("Pixel %d: R=%d, G=%d, B=%d", 
                    i,
                    (pixels[i] >> 16) & 0xFF,
                    (pixels[i] >> 8) & 0xFF,
                    pixels[i] & 0xFF
                ));
            }

            // Convert to BGR and normalize to [0, 1] exactly like cv2.imread
            float[][] pixelValues = new float[64][64];
            
            // Log preprocessing details
            Log.d(TAG, "Starting image preprocessing (OpenCV-style BGR)");
            
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int pixel = bitmap.getPixel(x, y);
                    
                    // Extract RGB values and convert to BGR (model was trained with OpenCV which uses BGR)
                    int r = (pixel >> 16) & 0xFF;
                    int g = (pixel >> 8) & 0xFF;
                    int b = pixel & 0xFF;
                    
                    // Convert to BGR and normalize to [0,1] - match training preprocessing exactly
                    input[0][y][x][0] = b / 255.0f;  // Blue channel first (OpenCV/model expects BGR)
                    input[0][y][x][1] = g / 255.0f;  // Green in middle
                    input[0][y][x][2] = r / 255.0f;  // Red last
                    
                    // Store average pixel value for debugging
                    pixelValues[y][x] = (r + g + b) / 3.0f;
                }
            }
            bitmap.recycle();

            // Log preprocessing statistics
            float[] channelMin = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
            float[] channelMax = {Float.MIN_VALUE, Float.MIN_VALUE, Float.MIN_VALUE};
            float[] channelMean = {0, 0, 0};
            
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    for (int c = 0; c < 3; c++) {
                        float val = input[0][y][x][c];
                        channelMin[c] = Math.min(channelMin[c], val);
                        channelMax[c] = Math.max(channelMax[c], val);
                        channelMean[c] += val;
                    }
                }
            }
            
            for (int c = 0; c < 3; c++) {
                channelMean[c] /= (64 * 64);
                Log.d(TAG, String.format("Channel %d stats - Min: %.3f, Max: %.3f, Mean: %.3f",
                    c, channelMin[c], channelMax[c], channelMean[c]));
            }

            // Debug log for pixel values
            Log.d(TAG, "Image statistics:");
            float min = Float.MAX_VALUE, max = Float.MIN_VALUE, avg = 0;
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    min = Math.min(min, pixelValues[y][x]);
                    max = Math.max(max, pixelValues[y][x]);
                    avg += pixelValues[y][x];
                }
            }
            avg /= (64 * 64);
            Log.d(TAG, String.format("Pixel values - Min: %.3f, Max: %.3f, Avg: %.3f", min, max, avg));

            // Run inference
            Log.d(TAG, "Starting model inference");
            interpreter.run(input, output);

            // Just use raw model outputs directly (no thresholds or normalization)
            Log.d(TAG, "Raw model outputs:");
            for (int i = 0; i < 5; i++) {
                Log.d(TAG, String.format("%s: %.4f", WBC_CLASSES[i], output[0][i]));
            }
            
            // Convert raw probabilities to integer percentages for UI
            int[] counts = new int[5];
            for (int i = 0; i < 5; i++) {
                counts[i] = Math.round(output[0][i] * 100f);
            }            // Log raw model percentages
            Log.d(TAG, "Model output percentages:");
            for (int i = 0; i < 5; i++) {
                Log.d(TAG, String.format("%s: %d%%", 
                    WBC_CLASSES[i], counts[i]));
            }

            // Show results using raw model outputs
            StringBuilder sb = new StringBuilder("Analysis Results:\n");
            for (int i = 0; i < WBC_CLASSES.length; i++) {
                sb.append(String.format("%s: %d%%\n", WBC_CLASSES[i], counts[i]));
            }
            txtResult.setText(sb.toString());
            
            // Navigate to results screen with raw model percentages
            navigateToResults(
                counts[4], // Neutrophil (index 4 in WBC_CLASSES)
                counts[3], // Lymphocyte (index 3)
                counts[1], // Monocyte (index 1)
                counts[2], // Eosinophil (index 2)
                counts[0]  // Basophil (index 0)
            );
        } catch (Exception e) {
            Log.e(TAG, "Error during analysis", e);
            e.printStackTrace();
            runOnUiThread(() -> {
                txtResult.setText("❌ Analysis failed: " + e.getMessage());
                Toast.makeText(AiImageAnalysisActivity.this, "Analysis failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        } finally {
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
                if (originalBitmap != null) {
                    originalBitmap.recycle();
                }
                if (bitmap != null) {
                    bitmap.recycle();
                }
                if (interpreter != null) {
                    interpreter.close();
                    Log.d(TAG, "TFLite interpreter closed.");
                }
            } catch (IOException e) {
                Log.e(TAG, "Error closing resources", e);
            }
        }
    }
}
