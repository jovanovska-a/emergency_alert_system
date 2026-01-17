package com.example.emergencyalertsystem;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainUserActivity extends AppCompatActivity {

    private static final int LOCATION_REQUEST_CODE = 11;
    private static final long TRIPLE_TAP_TIMEOUT = 1000;

    SharedPreferences sharedPrefs;
    SharedPreferences.Editor editor;
    FirebaseFirestore db;

    private int policeTapCount = 0, doctorTapCount = 0, fireTapCount = 0;
    private long lastPoliceTap = 0, lastDoctorTap = 0, lastFireTap = 0;
    private String tappedAlertType = "";

    private FusedLocationProviderClient locationClient;
    private android.location.Location lastKnownLocation;
    private LocationCallback locationCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sharedPrefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        editor = sharedPrefs.edit();
        db = FirebaseFirestore.getInstance();
        locationClient = LocationServices.getFusedLocationProviderClient(this);

        ensureLocationPermissionAndStartUpdates();

        Toolbar toolbar = findViewById(R.id.include_toolbar);
        ImageView btnLogout = toolbar.findViewById(R.id.btn_logout);

        btnLogout.setOnClickListener(view -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(MainUserActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        CardView cardMap = findViewById(R.id.card3);
        CardView cardAccidents = findViewById(R.id.card4);
        CardView cardProfile = findViewById(R.id.card1);
        CardView cardAddAlert = findViewById(R.id.card2);

        cardMap.setOnClickListener(v ->
                startActivity(new Intent(MainUserActivity.this, MapActivity.class)));
        cardAccidents.setOnClickListener(v ->
                startActivity(new Intent(MainUserActivity.this, IncidentsActivity.class)));
        cardProfile.setOnClickListener(v ->
                startActivity(new Intent(MainUserActivity.this, ProfileViewActivity.class)));
        cardAddAlert.setOnClickListener(v ->
                startActivity(new Intent(MainUserActivity.this, AddIncidentActivity.class)));

        ImageView iconPoliceman = findViewById(R.id.icon_policeman);
        ImageView iconDoctor = findViewById(R.id.icon_doctor);
        ImageView iconFirefighter = findViewById(R.id.icon_firefighter);

        iconPoliceman.setOnClickListener(v -> handleTripleTap("Police", 0));
        iconDoctor.setOnClickListener(v -> handleTripleTap("Medical", 1));
        iconFirefighter.setOnClickListener(v -> handleTripleTap("Fire", 2));
    }

    private void ensureLocationPermissionAndStartUpdates() {
        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST_CODE
            );
        } else {
            startLocationUpdates();
        }
    }

    private void startLocationUpdates() {
        try {
            LocationRequest request = LocationRequest.create()
                    .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                    .setInterval(10_000)
                    .setFastestInterval(5_000);

            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    if (locationResult == null) return;
                    lastKnownLocation = locationResult.getLastLocation();
                }
            };

            locationClient.requestLocationUpdates(
                    request,
                    locationCallback,
                    getMainLooper()
            );
        } catch (SecurityException ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationCallback != null) {
            locationClient.removeLocationUpdates(locationCallback);
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_REQUEST_CODE) {
            boolean granted = false;
            if (grantResults.length > 0) {
                for (int result : grantResults) {
                    if (result == PackageManager.PERMISSION_GRANTED) {
                        granted = true;
                        break;
                    }
                }
            }
            if (granted) {
                startLocationUpdates();
            } else {
                Toast.makeText(this,
                        "Location permission is required for SOS alerts.",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleTripleTap(String alertType, int iconIndex) {
        long now = System.currentTimeMillis();

        if (iconIndex == 0) {
            if (now - lastPoliceTap < TRIPLE_TAP_TIMEOUT) policeTapCount++;
            else policeTapCount = 1;
            lastPoliceTap = now;
            if (policeTapCount == 3) {
                policeTapCount = 0;
                tappedAlertType = alertType;
                showConfirmationDialog();
            }
        } else if (iconIndex == 1) {
            if (now - lastDoctorTap < TRIPLE_TAP_TIMEOUT) doctorTapCount++;
            else doctorTapCount = 1;
            lastDoctorTap = now;
            if (doctorTapCount == 3) {
                doctorTapCount = 0;
                tappedAlertType = alertType;
                showConfirmationDialog();
            }
        } else if (iconIndex == 2) {
            if (now - lastFireTap < TRIPLE_TAP_TIMEOUT) fireTapCount++;
            else fireTapCount = 1;
            lastFireTap = now;
            if (fireTapCount == 3) {
                fireTapCount = 0;
                tappedAlertType = alertType;
                showConfirmationDialog();
            }
        }
    }

    private void showConfirmationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        TextView title = new TextView(this);
        title.setText("SOS");
        title.setPadding(60, 40, 40, 20);
        title.setTextSize(18);
        title.setTextColor(0xFF8F032D);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        builder.setCustomTitle(title)
                .setMessage("Are you sure you want to send an alert?")
                .setPositiveButton("Yes", (d, which) -> sendAlertToFirestore())
                .setNegativeButton("No", (d, which) -> d.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getWindow().setBackgroundDrawableResource(android.R.color.white);

        TextView messageView = dialog.findViewById(android.R.id.message);
        if (messageView != null) {
            messageView.setTextColor(0xFF333333);
            messageView.setTextSize(16);
        }

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(0xFF8F032D);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(0xFF8F032D);
    }


    private void sendAlertToFirestore() {
        String username = sharedPrefs.getString("username", "");

        if (username == null || username.isEmpty()) {
            Toast.makeText(this, "Username missing", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean fineGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_REQUEST_CODE
            );
            Toast.makeText(this,
                    "Location permission required for alerts.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("Users")
                .whereEqualTo("username", username)
                .limit(1)
                .get()
                .addOnSuccessListener(userSnap -> {
                    if (userSnap.isEmpty()) {
                        Toast.makeText(MainUserActivity.this,
                                "User not found.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    DocumentSnapshot userDoc = userSnap.getDocuments().get(0);
                    String userId = userDoc.getId();

                    db.collection("PersonalInfo")
                            .document(userId)
                            .get()
                            .addOnSuccessListener(piDoc -> {
                                String fullName = "";
                                if (piDoc.exists()) {
                                    fullName = piDoc.getString("fullName");
                                    if (fullName == null) fullName = "";
                                }
                                sendAlertWithFullName(username, fullName);
                            })
                            .addOnFailureListener(e -> Toast.makeText(
                                    MainUserActivity.this,
                                    "Failed to get personal info.",
                                    Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e -> Toast.makeText(
                        MainUserActivity.this,
                        "Failed to get user data.",
                        Toast.LENGTH_SHORT).show());
    }

    private void sendAlertWithFullName(String username, String fullName) {
        boolean fineGranted = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            Toast.makeText(this,
                    "Location permission required for alerts.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        android.location.Location loc = lastKnownLocation;
        if (loc != null) {
            handleLocationAndSendAlert(username, fullName, loc);
        } else {
            locationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location == null) {
                            Toast.makeText(MainUserActivity.this,
                                    "Location not ready yet. Try again in a few seconds.",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        handleLocationAndSendAlert(username, fullName, location);
                    })
                    .addOnFailureListener(e -> Toast.makeText(
                            MainUserActivity.this,
                            "Failed to get location.",
                            Toast.LENGTH_SHORT).show());
        }
    }

    private void handleLocationAndSendAlert(String username,
                                            String fullName,
                                            android.location.Location location) {

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        String locationString;
        Geocoder geocoder = new Geocoder(MainUserActivity.this);
        try {
            List<Address> addresses =
                    geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                locationString = addresses.get(0).getAddressLine(0);
            } else {
                locationString = String.format("Location: %.6f, %.6f",
                        latitude, longitude);
            }
        } catch (Exception e) {
            locationString = String.format("Location: %.6f, %.6f",
                    latitude, longitude);
        }

        Map<String, Object> alertData = new HashMap<>();
        alertData.put("timestamp", Timestamp.now());
        alertData.put("location", locationString);
        alertData.put("username", username);
        alertData.put("fullName", fullName);
        alertData.put("status", "Unresolved");
        alertData.put("type", tappedAlertType);

        db.collection("Alerts")
                .add(alertData)
                .addOnSuccessListener(docRef -> Toast.makeText(
                        MainUserActivity.this,
                        "Alert sent!",
                        Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(
                        MainUserActivity.this,
                        "Failed to send alert!",
                        Toast.LENGTH_SHORT).show());
    }
}
