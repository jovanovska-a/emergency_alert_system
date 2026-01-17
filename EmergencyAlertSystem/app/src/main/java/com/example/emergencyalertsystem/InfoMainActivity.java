package com.example.emergencyalertsystem;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.hbb20.CountryCodePicker;
import java.util.*;

public class InfoMainActivity extends AppCompatActivity {

    private boolean hasMadeSelection = false;
    private ImageView imgPreview, btnAttachPhoto;
    private TextView tvPlaceholder, tvInfo;
    private FrameLayout photoFrame;
    private ActivityResultLauncher<String> pickImageLauncher;
    private Uri selectedImageUri;
    private Button btnContinue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        photoFrame = findViewById(R.id.photo_frame);
        imgPreview = findViewById(R.id.img_preview);
        tvPlaceholder = findViewById(R.id.tv_preview_placeholder);
        btnAttachPhoto = findViewById(R.id.btn_attach_photo);
        btnContinue = findViewById(R.id.btn_continue);
        tvInfo = findViewById(R.id.tv_info);
        tvInfo.setVisibility(View.GONE);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        SharedPreferences sharedPrefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        String username = sharedPrefs.getString("username", null);

        CountryCodePicker ccp = findViewById(R.id.ccp);
        TextView ccpTextView = ccp.getTextView_selectedCountry();
        ccpTextView.setTextColor(0xFF333333);
        ccp.setOnCountryChangeListener(() -> ccpTextView.setTextColor(0xFF69B8C2));
        ccp.setDialogBackgroundColor(0xFFFFFFFF);
        ccp.setCcpDialogShowTitle(false);

        EditText edtBirthDate = findViewById(R.id.edt_birth_date);
        edtBirthDate.setFocusable(false);
        edtBirthDate.setClickable(true);
        edtBirthDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            new DatePickerDialog(
                    InfoMainActivity.this,
                    (view, selectedYear, selectedMonth, selectedDay) ->
                            edtBirthDate.setText(selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear),
                    year, month, day
            ).show();
        });

        Spinner genderSpinner = findViewById(R.id.spinner_gender);
        String[] genderOptions = {"Select gender", "Male", "Female"};
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, genderOptions
        ) {
            @Override
            public boolean isEnabled(int position) {
                return position != 0;
            }
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTypeface(ResourcesCompat.getFont(InfoMainActivity.this, R.font.poppins));
                view.setTextSize(13f);
                view.setTextColor(position == 0 && !hasMadeSelection ? 0xFF333333 : 0xFF69B8C2);
                return view;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTypeface(ResourcesCompat.getFont(InfoMainActivity.this, R.font.poppins));
                view.setTextSize(13);
                view.setTextColor(0xFF333333);
                view.setBackgroundColor(0xFFFFFFFF);
                return view;
            }
        };
        genderAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        genderSpinner.setAdapter(genderAdapter);
        genderSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != 0) hasMadeSelection = true;
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        imgPreview.setImageURI(uri);
                        imgPreview.setVisibility(View.VISIBLE);
                        tvPlaceholder.setVisibility(View.GONE);

                        imgPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imgPreview.setAdjustViewBounds(true);

                        imgPreview.post(() -> {
                            int maxWidth = photoFrame.getWidth();
                            int maxHeight = photoFrame.getHeight();
                            imgPreview.setMaxWidth(maxWidth);
                            imgPreview.setMaxHeight(maxHeight);
                        });
                    }
                }
        );
        btnAttachPhoto.setOnClickListener(v -> openGallery());
        photoFrame.setOnClickListener(v -> openGallery());
        btnContinue.setOnClickListener(v -> savePersonalInfo(db, username));
    }

    private void openGallery() {
        pickImageLauncher.launch("image/*");
    }

    private void savePersonalInfo(FirebaseFirestore db, String username) {
        if (username == null) return;

        EditText edtFirstName = findViewById(R.id.edt_first_name);
        EditText edtBirthDate = findViewById(R.id.edt_birth_date);
        EditText edtSSN = findViewById(R.id.edt_ssn);
        EditText edtHomeAddress = findViewById(R.id.edt_home_address);
        EditText edtPhone = findViewById(R.id.edt_phone);
        Spinner spinnerGender = findViewById(R.id.spinner_gender);
        EditText edtWorkTitle = findViewById(R.id.edt_work_title);
        EditText edtWorkAddress = findViewById(R.id.edt_work_address);
        CheckBox checkboxRead = findViewById(R.id.checkbox_read);
        CountryCodePicker ccp = findViewById(R.id.ccp);

        String fullName = edtFirstName.getText().toString().trim();
        String birthDate = edtBirthDate.getText().toString().trim();
        String ssn = edtSSN.getText().toString().trim();
        String homeAddress = edtHomeAddress.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String gender = spinnerGender.getSelectedItem().toString();
        boolean isCheckboxChecked = checkboxRead.isChecked();
        String selectedCountryCode = ccp.getSelectedCountryCodeWithPlus();

        Log.d("UploadDebug", "Selected Image URI: " + (selectedImageUri != null ? selectedImageUri.toString() : "NULL"));

        if (fullName.isEmpty() || birthDate.isEmpty() || ssn.isEmpty() ||
                homeAddress.isEmpty() || phone.isEmpty() || gender.equals("Select gender") ||
                selectedImageUri == null || !isCheckboxChecked) {

            tvInfo.setText("Please fill all required fields.");
            tvInfo.setVisibility(View.VISIBLE);
            return;
        }

        if (selectedCountryCode.equals("+389")) {
            if (!phone.matches("^7\\d{7}$")) {
                tvInfo.setText("Invalid phone number.");
                tvInfo.setVisibility(View.VISIBLE);
                return;
            }
        }

        String uid = Objects.requireNonNull(FirebaseAuth.getInstance().getCurrentUser()).getUid();

        StorageReference ref = FirebaseStorage.getInstance().getReference()
                .child("profile_pictures")
                .child(uid + ".jpg");

        ref.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    Log.d("UploadDebug", "Image uploaded successfully");
                    ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                        Log.d("UploadDebug", "Download URL: " + downloadUri.toString());

                        Map<String, Object> personalInfo = new HashMap<>();
                        personalInfo.put("username", username);
                        personalInfo.put("fullName", fullName);
                        personalInfo.put("birthDate", birthDate);
                        personalInfo.put("ssn", ssn);
                        personalInfo.put("homeAddress", homeAddress);
                        personalInfo.put("phone", selectedCountryCode + " " + phone);
                        personalInfo.put("gender", gender);
                        personalInfo.put("workTitle", edtWorkTitle.getText().toString().trim());
                        personalInfo.put("workAddress", edtWorkAddress.getText().toString().trim());
                        personalInfo.put("photoUri", downloadUri.toString());
                        personalInfo.put("bloodType", "");
                        personalInfo.put("pregnancyStatus", "");
                        personalInfo.put("insuranceStatus", "");

                        db.collection("PersonalInfo")
                                .document(uid)
                                .set(personalInfo, SetOptions.merge())
                                .addOnSuccessListener(aVoid -> {
                                    startActivity(new Intent(InfoMainActivity.this, InfoAdditionalActivity.class));
                                    finish();
                                })
                                .addOnFailureListener(e ->
                                        tvInfo.setText("Failed to save info: " + e.getMessage()));
                    }).addOnFailureListener(e ->
                            tvInfo.setText("Failed to get download URL: " + e.getMessage())
                    );
                })
                .addOnFailureListener(e -> {
                    Log.e("UploadDebug", "Image upload failed: " + e.getMessage());
                    tvInfo.setText("Photo upload failed: " + e.getMessage());
                });
    }
}
