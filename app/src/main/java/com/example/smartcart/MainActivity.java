package com.example.smartcart;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import android.widget.Button;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smartcart.Product;
import com.example.smartcart.ProductAdapter;



import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;

public class MainActivity extends AppCompatActivity {

    private final int REQUEST_CAMERA_PERMISSION = 1001;
    private PreviewView previewView;
    private TextView textView;
    private ExecutorService cameraExecutor;

    private Button scanButton;
    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<Product> productList = new ArrayList<>();
    private boolean scanning = false;
    private String lastScannedBarcode = "";
    int c=0;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.previewView);
        textView = findViewById(R.id.textView);

        scanButton = findViewById(R.id.scanButton);
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setNestedScrollingEnabled(false); // disables internal scroll
        adapter = new ProductAdapter(productList);
        recyclerView.setAdapter(adapter);
        recyclerView.setNestedScrollingEnabled(false);
        adjustRecyclerViewHeight(productList.size());



        scanButton.setOnClickListener(v -> {
            scanning = true;

        });

        cameraExecutor = Executors.newSingleThreadExecutor();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    REQUEST_CAMERA_PERMISSION);
        }
    }

@SuppressLint("UnsafeOptInUsageError")
private void startCamera() {
    ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

    cameraProviderFuture.addListener(() -> {
        try {
            ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

            // Preview
            androidx.camera.core.Preview preview = new androidx.camera.core.Preview.Builder()
                    .build();

            preview.setSurfaceProvider(previewView.getSurfaceProvider());

            // Camera selector
            CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

            // ImageAnalysis
            ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                    .setTargetResolution(new Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build();

            BarcodeScanner scanner = BarcodeScanning.getClient();

            imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
                if (!scanning) {
                    imageProxy.close();
                    return;
                }

                android.media.Image mediaImage = imageProxy.getImage();
                if (mediaImage != null) {
                    InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());

                    scanner.process(image)
                            .addOnSuccessListener(barcodes -> {
                                if (!barcodes.isEmpty()) {
                                    String rawValue = barcodes.get(0).getRawValue();
                                    if (rawValue != null) {
                                        c++;

                                        runOnUiThread(() -> {
                                            textView.setText("Barcode: " + rawValue);
                                            Log.d("mytag",rawValue+" "+c);
                                            fetchProductDetails(rawValue);
                                            scanning = false;  // Stop further scans
                                        });
                                    }
                                }
                            })
                            .addOnCompleteListener(task -> imageProxy.close());
                } else {
                    imageProxy.close();
                }
            });

            // Bind camera use cases
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

        } catch (ExecutionException | InterruptedException e) {
            e.printStackTrace();
        }
    }, ContextCompat.getMainExecutor(this));
}

    private void adjustRecyclerViewHeight(int itemCount) {
        int itemHeightDp = 35;
        float scale = getResources().getDisplayMetrics().density;
        int itemHeightPx = (int) (itemHeightDp * scale + 0.5f);

        int totalHeight = itemHeightPx * itemCount;

        ViewGroup.LayoutParams params = recyclerView.getLayoutParams();
        params.height = totalHeight;
        recyclerView.setLayoutParams(params);
    }

    @SuppressLint("MissingSuperCall")
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
        public void fetchProductDetails(String barcode) {
            new Thread(() -> {
                try {
                    URL url = new URL("https://world.openfoodfacts.org/api/v0/product/" + barcode + ".json");
                    HttpsURLConnection conn = (HttpsURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(3000);
                    conn.setReadTimeout(3000);
                    conn.setRequestProperty("Accept", "application/json");

                    if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder result = new StringBuilder();
                        String line;
                        while ((line = in.readLine()) != null) {
                            result.append(line);
                        }
                        in.close();
                        JSONObject json = new JSONObject(result.toString());
                        if (json.getInt("status") == 1) {
                            JSONObject product = json.getJSONObject("product");

                            String name = product.optString("product_name", "Unknown");
                            String brand = product.optString("brands", "Unknown");
                            String expirationDateStr = product.optString("expiration_date", "not found");
                            Log.d("asl",expirationDateStr);;
                            if (!expirationDateStr.isEmpty()) {
                                Log.d("asl","hii inside if");
                                try {
                                    // Try parsing with known date format — adjust if needed
                                    Log.d("asl","hii inside try");
                                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                                    Date expirationDate = sdf.parse(expirationDateStr);
                                    Date currentDate = new Date();

                                    long diff = expirationDate.getTime() - currentDate.getTime();
                                    long daysLeft = diff / (1000 * 60 * 60 * 24);

                                    if (daysLeft < 0) {
                                        runOnUiThread(() -> {
                                            AlertDialog.Builder builder = new AlertDialog.Builder(this);
                                            builder.setTitle("Product Expired!");
                                            builder.setMessage("This product has expired!\nDo you want to stop the vibration?");
                                            builder.setCancelable(false);

                                            final Vibrator vibe = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                                            VibrationEffect effect = null;
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                effect = VibrationEffect.createOneShot(60000, VibrationEffect.DEFAULT_AMPLITUDE);
                                                vibe.vibrate(effect);
                                            }

                                            builder.setPositiveButton("Stop", (dialog, which) -> {
                                                vibe.cancel();
                                            });

                                            builder.show();
                                        });
                                    } else {
                                        runOnUiThread(() -> {
                                            Toast.makeText(this, "Days until expiry: " + daysLeft, Toast.LENGTH_LONG).show();
                                        });
                                    }
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }


                            double price = 1.0; // Default, as OpenFoodFacts doesn’t return price
                            try {
                              Log.d("asl",""+product.get("packaging.value"));
                                //  price = product.optDouble("price");
                                // Toast.makeText(this, "price = "+price, Toast.LENGTH_SHORT).show();
                              price = Double.parseDouble(product.optString("packaging.value", "1.0"));
                            } catch (Exception ignored) {}

                            String finalName = name;
                            double finalPrice = price;
                            runOnUiThread(() -> {
                                boolean found = false;
                                for (Product p : productList) {
                                    if (p.barcode.equals(barcode)) {
                                        p.quantity++;
                                        found = true;
                                        Vibrator vibe = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                                        vibe.vibrate(100);

                                        break;
                                    }
                                }

                                if (!found) {

                                    productList.add(new Product(finalName, brand, barcode, finalPrice));
                                    adjustRecyclerViewHeight(productList.size());
                                    Vibrator vibe = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                                    vibe.vibrate(100);

                                }

                                adapter.notifyDataSetChanged();
                                double total = 0;
                                for (Product p : productList) {
                                    total += p.getTotalPrice();
                                }
                                TextView totalPriceText = findViewById(R.id.totalPriceText);
                                totalPriceText.setText("Total: $" + String.format("%.2f", total));

                            });
                        }
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }




        @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
    }


}


//    @SuppressLint("UnsafeOptInUsageError")
//    private void startCamera() {
//        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
//
//        cameraProviderFuture.addListener(() -> {
//            try {
//                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
//
//                // Preview use case
//                androidx.camera.core.Preview preview = new androidx.camera.core.Preview.Builder()
//                        .build();
//
//                preview.setSurfaceProvider(previewView.getSurfaceProvider());
//
//                // Select back camera
//                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
//
//                // Image analysis use case for ML Kit barcode scanning
//                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
//                        .setTargetResolution(new Size(1280, 720))
//                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//                        .build();
//
//                BarcodeScanner scanner = BarcodeScanning.getClient();
//
//                imageAnalysis.setAnalyzer(cameraExecutor, imageProxy -> {
//                    @androidx.camera.core.ExperimentalGetImage
//                    android.media.Image mediaImage = imageProxy.getImage();
//                    if (mediaImage != null) {
//                        InputImage image =
//                                InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
//
//                        scanner.process(image)
//                                .addOnSuccessListener(barcodes -> {
//                                    processBarcodes(barcodes);
//                                })
//                                .addOnFailureListener(e -> {
//                                    // Log or handle error here
//                                })
//                                .addOnCompleteListener(task -> {
//                                    imageProxy.close();
//                                });
//                    } else {
//                        imageProxy.close();
//                    }
//                });
//
//                // Unbind use cases before rebinding
//                cameraProvider.unbindAll();
//
//                // Bind use cases to lifecycle
//                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);
//
//            } catch (ExecutionException | InterruptedException e) {
//                e.printStackTrace();
//            }
//        }, ContextCompat.getMainExecutor(this));
//    }


    //public void fetchProductDetails(String barcode) {
//        new Thread(() -> {
//            HttpsURLConnection urlConnection = null;
//            try {
//                URL url = new URL("https://world.openfoodfacts.org/api/v0/product/" + barcode + ".json");
//
//                urlConnection = (HttpsURLConnection) url.openConnection();
//                urlConnection.setRequestMethod("GET");
//                urlConnection.setConnectTimeout(10000); // 1 seconds
//                urlConnection.setReadTimeout(10000);    // 1 seconds
//                urlConnection.setRequestProperty("Accept", "application/json");
//                Log.d("Product Info",urlConnection.toString());
//
//                Log.d("Product Info", "Connecting to URL: " + url);
//
//                long responseCode = urlConnection.getResponseCode();
//                Log.d("Product Info", "HTTP response code: " + responseCode);
//
//                if (responseCode == HttpURLConnection.HTTP_OK) {
//                    BufferedReader in = new BufferedReader(new InputStreamReader(urlConnection.getInputStream()));
//                    StringBuilder result = new StringBuilder();
//                    String line;
//                    while ((line = in.readLine()) != null) {
//                        result.append(line);
//                    }
//                    in.close();
//
//                    JSONObject jsonObject = new JSONObject(result.toString());
//                    int status = jsonObject.getInt("status");
//                    Log.d("Product Info", "Status: " + status);
//
//                    if (status == 1) {
//                        JSONObject product = jsonObject.getJSONObject("product");
//                        String price = product.optString("price");
//                        String name = product.optString("product_name", "N/A");
//                        String brand = product.optString("brands", "N/A");
//                        String ingredients = product.optString("ingredients_text", "N/A");
//
//                        Log.d("Product Info", "Name: " + name + ", Brand: " + brand + ", Ingredients: " + ingredients);
//
//                        runOnUiThread(() -> textView.setText("Product: " + name));
//                    } else {
//                        Log.e("Product Info", "Product not found");
//                    }
//                } else {
//                    Log.e("Product Info", "Non-OK response: " + responseCode);
//                }
//
//            } catch (Exception e) {
//                e.printStackTrace();
//            } finally {
//                if (urlConnection != null) {
//                    urlConnection.disconnect();
//                }
//            }
//        }).start();
//    }