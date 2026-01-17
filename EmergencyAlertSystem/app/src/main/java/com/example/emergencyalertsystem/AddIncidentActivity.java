package com.example.emergencyalertsystem;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AddIncidentActivity extends AppCompatActivity {

    private static final int PICK_IMAGES_REQUEST_CODE = 123;
    private static final int PLACE_PICKER_REQUEST_CODE = 1111;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private static final int MEDIA_PERMISSION_REQUEST_CODE = 1010;

    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private String createdIncidentId;
    private final ArrayList<Uri> photoUris = new ArrayList<>();

    private RecyclerView rvPhotos;
    private PhotoAdapter photoAdapter;
    private TextView tvPreviewPlaceholder;
    private TextView tvLocationPlaceholder;
    private TextView tvInfo;

    private String pickedAddress = "";
    private double pickedLat, pickedLng;

    private ProgressBar progressBarUpload;
    private final Handler handler = new Handler();

    private Spinner spinnerIncidentType;
    private final boolean[] hasSelectedIncident = {false};

    private String currentUsername;
    private String currentUserUid;

    private int currentUploadProgress = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_incident);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        progressBarUpload = findViewById(R.id.progress_upload);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvPreviewPlaceholder = findViewById(R.id.tv_preview_placeholder);
        tvLocationPlaceholder = findViewById(R.id.tv_location_placeholder);
        tvInfo = findViewById(R.id.tv_info);

        rvPhotos = findViewById(R.id.rv_photos);
        rvPhotos.setLayoutManager(new GridLayoutManager(this, 3));
        photoAdapter = new PhotoAdapter(photoUris, this, listSize -> {
            rvPhotos.setVisibility(listSize == 0 ? RecyclerView.GONE : RecyclerView.VISIBLE);
            updateUploadPhotosLabelColor();
        });
        rvPhotos.setAdapter(photoAdapter);

        spinnerIncidentType = findViewById(R.id.spinner_incident_type);
        setupIncidentSpinner();

        SharedPreferences prefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        currentUsername = prefs.getString("username", "");
        currentUserUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        findViewById(R.id.btn_attach_photo).setOnClickListener(v -> checkMediaPermissionAndPick());
        findViewById(R.id.btn_select_location).setOnClickListener(v -> checkLocationPermissionAndPick());

        Button btnAddAlert = findViewById(R.id.btn_add_alert);
        btnAddAlert.setOnClickListener(v -> {
            String title = ((EditText) findViewById(R.id.et_title)).getText().toString().trim();
            String description = ((EditText) findViewById(R.id.et_description)).getText().toString().trim();
            String location = pickedAddress != null ? pickedAddress.trim() : "";
            String incidentType = spinnerIncidentType.getSelectedItem().toString();

            if (title.isEmpty() || description.isEmpty() || location.isEmpty()
                    || !hasSelectedIncident[0] || pickedLat == 0 || pickedLng == 0) {
                tvInfo.setText("Please fill all the required fields.");
                tvInfo.setVisibility(View.VISIBLE);
                return;
            } else {
                tvInfo.setVisibility(View.INVISIBLE);
            }

            saveIncident(title, description, location, pickedLat, pickedLng, photoUris, incidentType);
        });

        updateUploadPhotosLabelColor();
    }

    private void setupIncidentSpinner() {
        String[] incidentTypes = {
                "Select incident type",
                "Crime",
                "Road",
                "Natural Disaster",
                "Fire",
                "Animal",
                "Other"
        };

        ArrayAdapter<String> incidentAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, incidentTypes) {

            @Override
            public boolean isEnabled(int position) {
                return position != 0;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTypeface(ResourcesCompat.getFont(getContext(), R.font.poppins));
                view.setTextSize(13);
                view.setBackgroundColor(0xFFFFFFFF);
                view.setTextColor(position == 0 && !hasSelectedIncident[0]
                        ? 0xFF333333 : 0xFF69B8C2);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTypeface(ResourcesCompat.getFont(getContext(), R.font.poppins));
                view.setTextSize(13);
                view.setBackgroundColor(0xFFFFFFFF);
                view.setTextColor(0xFF333333);
                return view;
            }
        };

        incidentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIncidentType.setAdapter(incidentAdapter);

        spinnerIncidentType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                hasSelectedIncident[0] = position != 0;
                ((ArrayAdapter<?>) spinnerIncidentType.getAdapter()).notifyDataSetChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void updateUploadPhotosLabelColor() {
        tvPreviewPlaceholder.setTextColor(photoUris.isEmpty() ? 0xFF333333 : 0xFF69B8C2);
    }

    private void checkMediaPermissionAndPick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        MEDIA_PERMISSION_REQUEST_CODE
                );
                return;
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        MEDIA_PERMISSION_REQUEST_CODE
                );
                return;
            }
        }
        selectPhotos();
    }

    private void selectPhotos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
            intent.putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, 10);
            startActivityForResult(intent, PICK_IMAGES_REQUEST_CODE);
        } else {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            startActivityForResult(intent, PICK_IMAGES_REQUEST_CODE);
        }
    }

    private void checkLocationPermissionAndPick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE
            );
        } else {
            openLocationPicker();
        }
    }

    private void openLocationPicker() {
        Intent intent = new Intent(AddIncidentActivity.this, MapLocationPickerActivity.class);
        startActivityForResult(intent, PLACE_PICKER_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openLocationPicker();
            } else {
                Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
            }
        }

        if (requestCode == MEDIA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                selectPhotos();
            } else {
                Toast.makeText(this, "Photo access permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressLint("WrongConstant")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGES_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            int maxTotal = 10;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && data.getClipData() == null && data.getData() == null) {
                ArrayList<Uri> uris = data.getParcelableArrayListExtra(MediaStore.EXTRA_PICK_IMAGES_MAX);
                if (uris != null) {
                    for (Uri u : uris) {
                        if (photoUris.size() >= maxTotal) break;
                        takePersistableIfNeeded(u);
                        photoUris.add(u);
                    }
                }
            }

            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    if (photoUris.size() >= maxTotal) break;
                    Uri imageUri = data.getClipData().getItemAt(i).getUri();
                    takePersistableIfNeeded(imageUri);
                    photoUris.add(imageUri);
                }
            } else if (data.getData() != null) {
                if (photoUris.size() < maxTotal) {
                    Uri imageUri = data.getData();
                    takePersistableIfNeeded(imageUri);
                    photoUris.add(imageUri);
                }
            }

            photoAdapter.notifyDataSetChanged();
            rvPhotos.setVisibility(photoUris.isEmpty() ? RecyclerView.GONE : RecyclerView.VISIBLE);
            updateUploadPhotosLabelColor();
        }

        if (requestCode == PLACE_PICKER_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            pickedLat = data.getDoubleExtra("latitude", 0);
            pickedLng = data.getDoubleExtra("longitude", 0);
            getAddressFromLocation(pickedLat, pickedLng);
        }
    }

    private void takePersistableIfNeeded(Uri uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            final int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
            try {
                getContentResolver().takePersistableUriPermission(uri, flags);
            } catch (SecurityException ignored) {
            }
        }
    }

    private void getAddressFromLocation(double latitude, double longitude) {
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);

                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    String addressText = address.getAddressLine(0);
                    runOnUiThread(() -> {
                        pickedAddress = addressText;
                        tvLocationPlaceholder.setText(addressText);
                        tvLocationPlaceholder.setTextColor(0xFF69B8C2);
                    });
                } else {
                    runOnUiThread(() -> {
                        String locationText = String.format(Locale.getDefault(),
                                "Location: %.4f, %.4f", latitude, longitude);
                        pickedAddress = locationText;
                        tvLocationPlaceholder.setText(locationText);
                        tvLocationPlaceholder.setTextColor(0xFF69B8C2);
                    });
                }
            } catch (IOException e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    String locationText = String.format(Locale.getDefault(),
                            "Location: %.4f, %.4f", latitude, longitude);
                    pickedAddress = locationText;
                    tvLocationPlaceholder.setText(locationText);
                    tvLocationPlaceholder.setTextColor(0xFF69B8C2);
                });
            }
        }).start();
    }

    private byte[] compressImage(Uri imageUri, int maxDimension) {
        try (InputStream inputStream = getContentResolver().openInputStream(imageUri)) {
            Bitmap original = BitmapFactory.decodeStream(inputStream);
            if (original == null) return null;

            int width = original.getWidth();
            int height = original.getHeight();
            float scale = Math.min((float) maxDimension / width, (float) maxDimension / height);
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);

            Bitmap resized = Bitmap.createBitmap(original, 0, 0, width, height, matrix, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 95, baos);
            original.recycle();
            resized.recycle();
            return baos.toByteArray();
        } catch (Exception e) {
            Log.e("CompressImage", "Compression failed: " + e.getMessage());
            return null;
        }
    }

    private void saveIncident(
            String title,
            String description,
            String location,
            double lat,
            double lng,
            List<Uri> photoUris,
            String incidentType
    ) {
        Map<String, Object> incident = new HashMap<>();
        incident.put("title", title);
        incident.put("description", description);
        incident.put("location", location);
        incident.put("latitude", lat);
        incident.put("longitude", lng);
        incident.put("incidentType", incidentType);
        incident.put("timestamp", FieldValue.serverTimestamp());
        incident.put("imageUrls", new ArrayList<String>());
        incident.put("username", currentUsername);
        incident.put("userUid", currentUserUid);
        incident.put("status", "Unresolved");

        progressBarUpload.setVisibility(View.VISIBLE);
        progressBarUpload.setProgress(0);
        currentUploadProgress = 0;

        db.collection("Incidents")
                .add(incident)
                .addOnSuccessListener(documentRef -> {
                    createdIncidentId = documentRef.getId();
                    uploadPhotosToIncident(createdIncidentId, new ArrayList<>(photoUris), () -> {
                        progressBarUpload.setVisibility(View.GONE);
                        startActivity(new Intent(AddIncidentActivity.this, IncidentsActivity.class));
                        finish();
                    });
                })
                .addOnFailureListener(e -> {
                    progressBarUpload.setVisibility(View.GONE);
                });
    }


    private void uploadPhotosToIncident(
            String incidentId,
            List<Uri> photoUris,
            Runnable onAllUploadsComplete
    ) {
        if (photoUris.isEmpty()) {
            currentUploadProgress = 100;
            progressBarUpload.setProgress(100);
            db.collection("Incidents").document(incidentId)
                    .update("imageUrls", new ArrayList<String>())
                    .addOnSuccessListener(aVoid -> {
                        onAllUploadsComplete.run();
                    })
                    .addOnFailureListener(e -> {
                        progressBarUpload.setVisibility(View.GONE);
                        onAllUploadsComplete.run();
                    });
            return;
        }

        StorageReference incidentRef = storage.getReference().child("incidents/" + incidentId);
        List<Task<Uri>> uploadTasks = new ArrayList<>();
        int totalPhotos = photoUris.size();
        List<String> successfulUrls = new ArrayList<>();

        for (int i = 0; i < totalPhotos; i++) {
            Uri photoUri = photoUris.get(i);
            byte[] compressedBytes = compressImage(photoUri, 1024);
            if (compressedBytes == null || compressedBytes.length == 0) continue;

            final int index = i;
            StorageReference photoRef = incidentRef.child("photo_" + index + ".jpg");
            Task<Uri> uploadTask = photoRef.putBytes(compressedBytes)
                    .continueWithTask(task -> photoRef.getDownloadUrl())
                    .addOnSuccessListener(uri -> {
                        successfulUrls.add(uri.toString());

                        int progress = (int) ((successfulUrls.size() / (float) totalPhotos) * 100);
                        currentUploadProgress = progress;
                        progressBarUpload.setProgress(progress);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Upload", "Photo " + index + " failed: " + e.getMessage());

                        int doneCount = successfulUrls.size() + 1;
                        int progress = (int) ((doneCount / (float) totalPhotos) * 100);
                        currentUploadProgress = progress;
                        progressBarUpload.setProgress(progress);
                    });

            uploadTasks.add(uploadTask);
        }

        Tasks.whenAll(uploadTasks).addOnCompleteListener(task -> {
            db.collection("Incidents").document(incidentId)
                    .update("imageUrls", successfulUrls)
                    .addOnSuccessListener(aVoid -> {
                        if (currentUploadProgress < 100) {
                            currentUploadProgress = 100;
                            progressBarUpload.setProgress(100);
                        }
                        onAllUploadsComplete.run();
                    })
                    .addOnFailureListener(e -> {
                        progressBarUpload.setVisibility(View.GONE);
                        onAllUploadsComplete.run();
                    });
        });
    }
}
