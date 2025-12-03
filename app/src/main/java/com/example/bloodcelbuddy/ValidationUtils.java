package com.example.bloodcelbuddy;

import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;
import android.graphics.Bitmap;
import java.io.File;

/**
 * Utility class for input validation and checking in BloodCelBuddy app
 */
public class ValidationUtils {
    
    /**
     * Checks if the given image URI is valid and points to an image file
     * @param context Application context
     * @param imageUri URI of the image to validate
     * @return true if the URI is valid and points to an image, false otherwise
     */
    public static boolean isValidImageUri(Context context, Uri imageUri) {
        if (imageUri == null) {
            return false;
        }

        try {
            String mimeType = context.getContentResolver().getType(imageUri);
            return mimeType != null && mimeType.startsWith("image/");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Validates if the bitmap is suitable for model inference
     * @param bitmap Bitmap to validate
     * @return true if the bitmap is valid for model inference
     */
    public static boolean isValidBitmapForInference(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return false;
        }
        
        // Check minimum dimensions (model expects 64x64)
        return bitmap.getWidth() >= 64 && bitmap.getHeight() >= 64;
    }

    /**
     * Checks if the file extension is supported for analysis
     * @param uri URI of the file to check
     * @return true if the file extension is supported
     */
    public static boolean isSupportedImageFormat(Uri uri) {
        String extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString());
        if (extension != null) {
            extension = extension.toLowerCase();
            return extension.equals("jpg") || 
                   extension.equals("jpeg") || 
                   extension.equals("png");
        }
        return false;
    }

    /**
     * Validates model file existence and size
     * @param modelFile File object pointing to the TFLite model
     * @return true if the model file is valid
     */
    public static boolean isValidModelFile(File modelFile) {
        if (modelFile == null || !modelFile.exists()) {
            return false;
        }
        
        // Check if file size is reasonable (typical tflite model size range)
        long fileSize = modelFile.length();
        return fileSize > 0 && fileSize < 100 * 1024 * 1024; // Less than 100MB
    }

    /**
     * Validates if the prediction values are within expected range
     * @param predictions Array of prediction values
     * @return true if predictions are valid
     */
    public static boolean areValidPredictions(float[] predictions) {
        if (predictions == null || predictions.length != 5) { // Expecting 5 classes
            return false;
        }

        float sum = 0;
        for (float pred : predictions) {
            if (pred < 0 || pred > 1) { // Predictions should be between 0 and 1
                return false;
            }
            sum += pred;
        }

        // Sum should be approximately 1 (allowing for small floating point errors)
        return Math.abs(sum - 1.0f) < 0.01f;
    }

    /**
     * Checks if the device has enough memory for processing
     * @param requiredMemory Required memory in bytes
     * @return true if enough memory is available
     */
    public static boolean hasEnoughMemory(long requiredMemory) {
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long freeMemory = runtime.freeMemory();
        long totalMemory = runtime.totalMemory();
        long availableMemory = maxMemory - (totalMemory - freeMemory);
        
        return availableMemory >= requiredMemory;
    }
}
