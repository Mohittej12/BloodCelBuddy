package com.example.bloodcelbuddy;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

public class ModelManager {
    private static final String MODEL_NAME = "wbc_model.tflite";
    private static final String SERVER_URL = "http://180.235.121.253:8004/";
    private static final String MODEL_HASH_URL = SERVER_URL + "/model_info";
    private static final String MODEL_DOWNLOAD_URL = SERVER_URL + "/model.tflite";
    private static final String TAG = "ModelManager";
    private static final String PREF_NAME = "ModelPrefs";
    private static final String PREF_MODEL_HASH = "model_hash";

    public static String getLocalModelPath(Context context) {
        return context.getFilesDir().getAbsolutePath() + "/" + MODEL_NAME;
    }

    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnected();
    }

    public interface ModelCallback {
        void onModelReady(java.io.File modelFile);
        void onModelError(String error);
    }

    public static void ensureLatestModel(Context context, ModelCallback callback) {
        String localPath = getLocalModelPath(context);
        java.io.File localModel = new java.io.File(localPath);

        // If no network, use local model if available
        if (!isNetworkAvailable(context)) {
            Log.d(TAG, "No internet — using local model if available");
            if (localModel.exists()) {
                callback.onModelReady(localModel);
            } else {
                callback.onModelError("No internet connection and no local model available");
            }
            return;
        }

        // Check for updates in background
        new Thread(() -> {
            try {
                String serverHash = getServerModelHash();
                String localHash = localModel.exists() ? getFileHash(localModel) : "";

                if (!serverHash.equals(localHash)) {
                    Log.d(TAG, "Downloading updated model...");
                    if (downloadModel(MODEL_DOWNLOAD_URL, localPath)) {
                        callback.onModelReady(localModel);
                    } else {
                        if (localModel.exists()) {
                            callback.onModelReady(localModel);
                        } else {
                            callback.onModelError("Failed to download model and no local model available");
                        }
                    }
                } else {
                    Log.d(TAG, "Local model is up-to-date");
                    callback.onModelReady(localModel);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error ensuring latest model", e);
                if (localModel.exists()) {
                    callback.onModelReady(localModel);
                } else {
                    callback.onModelError("Error checking for model updates: " + e.getMessage());
                }
            }
        }).start();
    }

    private static String getServerModelHash() {
        try {
            URL url = new URL(MODEL_HASH_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.connect();

            InputStream in = conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            int ch;
            while ((ch = in.read()) != -1) sb.append((char) ch);
            JSONObject json = new JSONObject(sb.toString());
            return json.getString("hash");
        } catch (Exception e) {
            Log.e(TAG, "Error fetching model hash", e);
            return "";
        }
    }

    private static boolean downloadModel(String urlStr, String destPath) {
        InputStream in = null;
        FileOutputStream out = null;
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.connect();

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "Server returned HTTP " + conn.getResponseCode());
                return false;
            }

            in = new BufferedInputStream(conn.getInputStream());
            out = new FileOutputStream(destPath);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }

            Log.d(TAG, "Model downloaded successfully");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Model download failed", e);
            return false;
        } finally {
            try {
                if (out != null) out.close();
                if (in != null) in.close();
            } catch (Exception e) {
                Log.e(TAG, "Error closing streams", e);
            }
        }
    }

    private static String getFileHash(java.io.File file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            InputStream fis = new java.io.FileInputStream(file);
            byte[] buffer = new byte[4096];
            int n;
            while ((n = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, n);
            }
            fis.close();

            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            Log.e(TAG, "Error calculating file hash", e);
            return "";
        }
    }
}