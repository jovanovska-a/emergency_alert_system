package com.example.emergencyalertsystem;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

public class ProfileViewActivity extends AppCompatActivity {

    private TextView tvFullNameHeader;
    private TextView tvBirthDate, tvPhone, tvHomeAddress,
            tvWorkTitle, tvWorkAddress;
    private TextView tvGender, tvSsn, tvBloodType,
            tvInsuranceStatus, tvPregnancyStatus;

    private TextView tvWorkTitleLabel, tvWorkAddressLabel;
    private TextView tvPregnancyStatusLabel;
    private TextView tvAllergiesLabel, tvAllergies;
    private TextView tvDiseasesLabel, tvDiseases;
    private TextView tvEmergencyContactsLabel, tvEmergencyContacts;

    private ImageView imgProfile;

    private FirebaseFirestore db;
    private String currentUsername;
    private String photoUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_person_alert_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvFullNameHeader = findViewById(R.id.tv_full_name_header);

        tvBirthDate       = findViewById(R.id.tv_birth_date);
        tvPhone           = findViewById(R.id.tv_phone);
        tvHomeAddress     = findViewById(R.id.tv_home_address);
        tvWorkTitle       = findViewById(R.id.tv_work_title);
        tvWorkAddress     = findViewById(R.id.tv_work_address);
        tvGender          = findViewById(R.id.tv_gender);
        tvSsn             = findViewById(R.id.tv_ssn);
        tvBloodType       = findViewById(R.id.tv_blood_type);
        tvInsuranceStatus = findViewById(R.id.tv_insurance_status);
        tvPregnancyStatus = findViewById(R.id.tv_pregnancy_status);

        tvWorkTitleLabel         = findViewById(R.id.label_work_title);
        tvWorkAddressLabel       = findViewById(R.id.label_work_address);
        tvPregnancyStatusLabel   = findViewById(R.id.label_pregnancy_status);
        tvAllergiesLabel         = findViewById(R.id.label_allergies);
        tvAllergies              = findViewById(R.id.tv_allergies);
        tvDiseasesLabel          = findViewById(R.id.label_diseases);
        tvDiseases               = findViewById(R.id.tv_diseases);
        tvEmergencyContactsLabel = findViewById(R.id.label_emergency_contacts);
        tvEmergencyContacts      = findViewById(R.id.tv_emergency_contacts);

        imgProfile = findViewById(R.id.img_profile);

        imgProfile.setOnClickListener(v -> {
            if (photoUrl != null && !photoUrl.isEmpty()) {
                FullScreenImageActivity.start(ProfileViewActivity.this, photoUrl);
            } else {
                Toast.makeText(ProfileViewActivity.this,
                        "No profile photo available", Toast.LENGTH_SHORT).show();
            }
        });

        db = FirebaseFirestore.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadCurrentUsernameThenProfile();
    }

    private void loadCurrentUsernameThenProfile() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        db.collection("Users")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        Toast.makeText(this, "User document not found.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    currentUsername = doc.getString("username");
                    if (currentUsername == null || currentUsername.isEmpty()) {
                        Toast.makeText(this, "Username missing in profile.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    loadPersonInfoByUsername(currentUsername);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error loading user profile.", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    private void loadPersonInfoByUsername(String username) {
        db.collection("PersonalInfo")
                .whereEqualTo("username", username)
                .limit(1)
                .get()
                .addOnSuccessListener(this::bindPersonInfo)
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void bindPersonInfo(QuerySnapshot snap) {
        if (snap.isEmpty()) {
            Toast.makeText(this, "Personal info not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Profile info = snap.getDocuments().get(0).toObject(Profile.class);
        if (info == null) {
            Toast.makeText(this, "Failed to read personal info.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String fullName = nonEmpty(info.getFullName());
        tvFullNameHeader.setText(fullName);

        tvBirthDate.setText(nonEmpty(info.getBirthDate()));
        tvPhone.setText(nonEmpty(info.getPhone()));
        tvHomeAddress.setText(nonEmpty(info.getHomeAddress()));
        tvSsn.setText(nonEmpty(info.getSsn()));
        tvBloodType.setText(nonEmpty(info.getBloodType()));
        tvInsuranceStatus.setText(nonEmpty(info.getInsuranceStatus()));

        String workTitle   = nonEmpty(info.getWorkTitle());
        String workAddress = nonEmpty(info.getWorkAddress());

        if (workTitle.equals("-")) {
            tvWorkTitleLabel.setVisibility(View.GONE);
            tvWorkTitle.setVisibility(View.GONE);
        } else {
            tvWorkTitleLabel.setVisibility(View.VISIBLE);
            tvWorkTitle.setVisibility(View.VISIBLE);
            tvWorkTitle.setText(workTitle);
        }

        if (workAddress.equals("-")) {
            tvWorkAddressLabel.setVisibility(View.GONE);
            tvWorkAddress.setVisibility(View.GONE);
        } else {
            tvWorkAddressLabel.setVisibility(View.VISIBLE);
            tvWorkAddress.setVisibility(View.VISIBLE);
            tvWorkAddress.setText(workAddress);
        }

        String gender = nonEmpty(info.getGender());
        tvGender.setText(gender);

        if (gender.equalsIgnoreCase("Male")) {
            tvPregnancyStatusLabel.setVisibility(View.GONE);
            tvPregnancyStatus.setVisibility(View.GONE);
        } else {
            tvPregnancyStatusLabel.setVisibility(View.VISIBLE);
            tvPregnancyStatus.setVisibility(View.VISIBLE);
            tvPregnancyStatus.setText(nonEmpty(info.getPregnancyStatus()));
        }

        if (info.getPhotoUri() != null && !info.getPhotoUri().isEmpty()) {
            photoUrl = info.getPhotoUri();

            Glide.with(this)
                    .load(photoUrl)
                    .centerCrop()
                    .into(imgProfile);
        } else {
            photoUrl = null;
        }

        loadRelatedData(info.getUsername());
    }

    private void loadRelatedData(String username) {
        // Allergies
        db.collection("Allergies")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder();
                    snap.getDocuments().forEach(doc -> {
                        String allergy = doc.getString("allergy");
                        if (allergy != null && !allergy.isEmpty()) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(allergy);
                        }
                    });

                    if (sb.length() == 0) {
                        tvAllergiesLabel.setVisibility(View.GONE);
                        tvAllergies.setVisibility(View.GONE);
                    } else {
                        tvAllergiesLabel.setVisibility(View.VISIBLE);
                        tvAllergies.setVisibility(View.VISIBLE);
                        tvAllergies.setText(sb.toString());
                    }
                });

        db.collection("ChronicDiseases")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder();
                    snap.getDocuments().forEach(doc -> {
                        String disease = doc.getString("disease");
                        if (disease != null && !disease.isEmpty()) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(disease);
                        }
                    });

                    if (sb.length() == 0) {
                        tvDiseasesLabel.setVisibility(View.GONE);
                        tvDiseases.setVisibility(View.GONE);
                    } else {
                        tvDiseasesLabel.setVisibility(View.VISIBLE);
                        tvDiseases.setVisibility(View.VISIBLE);
                        tvDiseases.setText(sb.toString());
                    }
                });

        db.collection("EmergencyContacts")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(snap -> {
                    StringBuilder sb = new StringBuilder();
                    snap.getDocuments().forEach(doc -> {
                        String name = doc.getString("name");
                        String number = doc.getString("number");
                        if (name != null && number != null &&
                                !name.isEmpty() && !number.isEmpty()) {
                            if (sb.length() > 0) sb.append("\n");
                            sb.append(name).append(": ").append(number);
                        }
                    });

                    if (sb.length() == 0) {
                        tvEmergencyContactsLabel.setVisibility(View.GONE);
                        tvEmergencyContacts.setVisibility(View.GONE);
                    } else {
                        tvEmergencyContactsLabel.setVisibility(View.VISIBLE);
                        tvEmergencyContacts.setVisibility(View.VISIBLE);
                        tvEmergencyContacts.setText(sb.toString());
                    }
                });
    }

    private String nonEmpty(String v) {
        return (v != null && !v.isEmpty()) ? v : "-";
    }
}
