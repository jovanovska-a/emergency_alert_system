package com.example.emergencyalertsystem;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.ArrayList;
import java.util.List;

public class MainResponderActivity extends AppCompatActivity {

    private static final int NOTIFICATION_REQUEST_CODE = 21;

    private RecyclerView rvAlerts;
    private AlertAdapter alertAdapter;
    private final List<Alert> alertList = new ArrayList<>();

    private FirebaseFirestore db;
    private String responderEmergency;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_responders_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.include_toolbar);
        ImageView btnLogout = toolbar.findViewById(R.id.btn_logout);

        rvAlerts = findViewById(R.id.rv_alerts);
        rvAlerts.setLayoutManager(new LinearLayoutManager(this));

        db = FirebaseFirestore.getInstance();

        ensureNotificationPermission();
        loadResponderProfileThenAlerts();

        btnLogout.setOnClickListener(view -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(MainResponderActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_REQUEST_CODE
                );
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NOTIFICATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications enabled.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(
                        this,
                        "Notifications are disabled; new alerts may not appear.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void loadResponderProfileThenAlerts() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        db.collection("Users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    responderEmergency = doc.exists() ? doc.getString("emergency") : null;

                    alertAdapter = new AlertAdapter(alertList, this, responderEmergency);
                    rvAlerts.setAdapter(alertAdapter);

                    loadAlertsFromFirestore();
                })
                .addOnFailureListener(e -> {
                    Log.e("RESPONDER", "Failed to load profile", e);

                    responderEmergency = null;
                    alertAdapter = new AlertAdapter(alertList, this, responderEmergency);
                    rvAlerts.setAdapter(alertAdapter);

                    loadAlertsFromFirestore();
                });

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> db.collection("Users")
                        .document(uid)
                        .update("fcmToken", token)
                        .addOnSuccessListener(a -> Log.d("RESPONDER", "✅ Token updated"))
                        .addOnFailureListener(e -> Log.e("RESPONDER", "❌ Token update failed", e))
                )
                .addOnFailureListener(e -> Log.e("RESPONDER", "❌ Token fetch failed", e));
    }

    private void loadAlertsFromFirestore() {
        db.collection("Alerts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((querySnapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    List<Alert> newAlerts = new ArrayList<>();
                    if (querySnapshot != null) {
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            Alert alert = Alert.fromDocument(doc);
                            if (alert != null) {
                                newAlerts.add(alert);
                            }
                        }
                    }

                    alertList.clear();
                    alertList.addAll(newAlerts);
                    alertAdapter.notifyDataSetChanged();
                });
    }
}
