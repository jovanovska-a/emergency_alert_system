package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class IncidentActivity extends AppCompatActivity {

    private static final String TAG = "IncidentActivity";

    private TextView tvTitle, tvTimestamp, tvDescription, tvLocation, tvCategory, tvReportedBy;
    private RecyclerView rvGallery;
    private LinearLayout layoutImages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_incident_details);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();

        String incidentId = getIntent().getStringExtra("incidentId");
        if (incidentId != null && !incidentId.isEmpty()) {
            loadFromFirestore(incidentId);
        } else {
            loadFromExtras();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String incidentId = intent.getStringExtra("incidentId");
        if (incidentId != null && !incidentId.isEmpty()) {
            loadFromFirestore(incidentId);
        }
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tv_incident_title);
        tvTimestamp = findViewById(R.id.tv_incident_timestamp);
        tvDescription = findViewById(R.id.tv_incident_description);
        tvLocation = findViewById(R.id.tv_incident_location);
        tvCategory = findViewById(R.id.tv_category);
        tvReportedBy = findViewById(R.id.tv_reported_by);
        rvGallery = findViewById(R.id.rv_gallery);
        layoutImages = findViewById(R.id.layout_images);

        if (rvGallery != null) {
            rvGallery.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        }
    }

    private void loadFromFirestore(String incidentId) {
        FirebaseFirestore.getInstance().collection("Incidents").document(incidentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Incident incident = documentSnapshot.toObject(Incident.class);
                        if (incident != null) {
                            populateUI(incident);
                        }
                    } else {
                        Toast.makeText(this, "Incident not found", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore load failed", e);
                    loadFromExtras();
                });
    }

    private void loadFromExtras() {
        String title = getIntent().getStringExtra("incident_title");
        String description = getIntent().getStringExtra("incident_description");
        String location = getIntent().getStringExtra("incident_location");
        String incidentType = getIntent().getStringExtra("incident_type");
        String username = getIntent().getStringExtra("username");
        long timestampMillis = getIntent().getLongExtra("incident_timestamp", -1);
        ArrayList<String> imageUrls = getIntent().getStringArrayListExtra("incident_images");

        tvTitle.setText(title != null ? title : "");
        tvDescription.setText(description != null ? description : "");
        tvLocation.setText(location != null ? location : "");

        if (incidentType != null && !incidentType.isEmpty()) {
            tvCategory.setText(incidentType);
        } else {
            tvCategory.setText("");
        }

        if (username != null && !username.isEmpty()) {
            tvReportedBy.setText(username);
        } else {
            tvReportedBy.setText("Unknown");
        }

        if (timestampMillis != -1) {
            String formatted = DateFormat.format("EEE dd/MM/yy 'at' HH:mm", new Date(timestampMillis)).toString();
            tvTimestamp.setText(formatted);
        } else {
            tvTimestamp.setText("");
        }

        setupGallery(imageUrls);
    }

    private void populateUI(Incident incident) {
        tvTitle.setText(incident.getTitle() != null ? incident.getTitle() : "");
        tvDescription.setText(incident.getDescription() != null ? incident.getDescription() : "");
        tvLocation.setText(incident.getLocation() != null ? incident.getLocation() : "");
        tvCategory.setText(incident.getIncidentType() != null ? incident.getIncidentType() : "");
        tvReportedBy.setText(incident.getUsername() != null ? incident.getUsername() : "Unknown");

        if (incident.getTimestamp() != null) {
            tvTimestamp.setText(DateFormat.format("EEE dd/MM/yy 'at' HH:mm", incident.getTimestamp().toDate()).toString());
        } else {
            tvTimestamp.setText("");
        }

        setupGallery(incident.getImageUrls());
    }

    private void setupGallery(List<String> imageUrls) {
        if (imageUrls != null && !imageUrls.isEmpty()) {
            layoutImages.setVisibility(View.VISIBLE);
            rvGallery.setVisibility(View.VISIBLE);

            GalleryAdapter galleryAdapter = new GalleryAdapter(
                    this,
                    imageUrls,
                    allUrls -> {
                        Intent intent = new Intent(IncidentActivity.this, FullGalleryActivity.class);
                        intent.putStringArrayListExtra("imageUrls", new ArrayList<>(allUrls));
                        intent.putExtra("start_position", GalleryAdapter.PREVIEW_LIMIT - 1);
                        startActivity(intent);
                    },
                    (allUrls, tappedPosition) -> {
                        Intent intent = new Intent(IncidentActivity.this, FullGalleryActivity.class);
                        intent.putStringArrayListExtra("imageUrls", new ArrayList<>(allUrls));
                        intent.putExtra("start_position", tappedPosition);
                        startActivity(intent);
                    }
            );
            rvGallery.setAdapter(galleryAdapter);
        } else {
            layoutImages.setVisibility(View.GONE);
            rvGallery.setVisibility(View.GONE);
        }
    }
}
