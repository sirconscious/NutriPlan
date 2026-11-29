package com.example.nutriplan.ui.food;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.nutriplan.R;
import com.example.nutriplan.ui.journal.JournalActivity;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Scan screen.
 *
 * CameraX shows the camera and gives us every frame (ImageAnalysis).
 * ML Kit reads the barcode in the frame. When a barcode is found we open
 * NutritionActivity with an Intent and pass the barcode with putExtra.
 *
 * There is also a text field to type a barcode by hand
 * (useful on the emulator, which has no real camera).
 */
public class ScanActivity extends AppCompatActivity {

    private static final String TAG = "ScanActivity";

    private PreviewView previewView;
    private EditText etBarcode;

    private BarcodeScanner barcodeScanner;
    private ExecutorService cameraExecutor;

    // true when we already found a barcode, so we do not open the next screen 10 times
    private volatile boolean barcodeHandled = false;

    // Asks the user for the camera permission (Android 6+ runtime permission)
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        previewView = findViewById(R.id.previewView);
        etBarcode = findViewById(R.id.etBarcode);
        Button btnLookup = findViewById(R.id.btnLookup);

        // Only food barcodes (EAN / UPC), it makes ML Kit faster
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E)
                .build();
        barcodeScanner = BarcodeScanning.getClient(options);
        cameraExecutor = Executors.newSingleThreadExecutor();

        btnLookup.setOnClickListener(v -> {
            String typed = etBarcode.getText().toString().trim();
            if (typed.isEmpty()) {
                Toast.makeText(this, R.string.barcode_empty, Toast.LENGTH_SHORT).show();
            } else {
                openNutritionScreen(typed);
            }
        });

        // Start the camera if we already have the permission, otherwise ask for it
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // When the user comes back from NutritionActivity, allow a new scan
        barcodeHandled = false;
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> providerFuture =
                ProcessCameraProvider.getInstance(this);

        providerFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = providerFuture.get();

                // 1. Preview: shows the camera image in the PreviewView
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // 2. Analysis: gives us frames to send to ML Kit (only the latest one)
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(cameraExecutor, this::analyzeFrame);

                // 3. Use the back camera, linked to the Activity lifecycle
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);

            } catch (Exception e) {
                Log.e(TAG, "Camera start failed", e);
                Toast.makeText(this, R.string.camera_error, Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    /** Called for every camera frame (on cameraExecutor). */
    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeFrame(@NonNull ImageProxy imageProxy) {
        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null || barcodeHandled) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(
                mediaImage, imageProxy.getImageInfo().getRotationDegrees());

        barcodeScanner.process(image)
                .addOnSuccessListener(barcodes -> onBarcodesFound(barcodes))
                .addOnFailureListener(e -> Log.w(TAG, "ML Kit failed on a frame", e))
                // Always close the frame, otherwise CameraX stops sending new ones
                .addOnCompleteListener(task -> imageProxy.close());
    }

    /** ML Kit listeners run on the main thread, so we can start an Activity here. */
    private void onBarcodesFound(List<Barcode> barcodes) {
        if (barcodeHandled || barcodes.isEmpty()) {
            return;
        }
        String value = barcodes.get(0).getRawValue();
        if (value != null && !value.isEmpty()) {
            barcodeHandled = true;
            openNutritionScreen(value);
        }
    }

    /** scan -> repository -> Room/API -> show nutrition (NutritionActivity does the lookup). */
    private void openNutritionScreen(String barcode) {
        Intent intent = new Intent(this, NutritionActivity.class);
        intent.putExtra(NutritionActivity.EXTRA_BARCODE, barcode);
        // Forward the journal date if we come from the journal (can be null)
        intent.putExtra(JournalActivity.EXTRA_DATE, getIntent().getStringExtra(JournalActivity.EXTRA_DATE));
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        barcodeScanner.close();
    }
}
