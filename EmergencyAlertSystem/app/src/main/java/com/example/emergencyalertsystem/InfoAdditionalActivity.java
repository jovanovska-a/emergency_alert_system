package com.example.emergencyalertsystem;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.AdapterView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.activity.EdgeToEdge;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.firestore.FirebaseFirestore;
import com.hbb20.CountryCodePicker;

import java.util.HashMap;
import java.util.Map;

public class InfoAdditionalActivity extends AppCompatActivity {

    private boolean[] hasSelectedBlood = {false};
    private boolean[] hasSelectedPregnancy = {false};
    private boolean[] hasSelectedInsurance = {false};

    private ChipGroup chipGroupDiseases, chipGroupAllergies, chipGroupEmergency;
    private EditText editTextDisease, editTextAllergy, editTextEmergency;
    private ImageButton btnAddDisease, btnAddAllergy, btnAddEmergency;
    private LinearLayout layoutNewEmergency;
    private EditText edtEmergencyName, edtEmergencyNumberInput;
    private ImageButton btnConfirmEmergency, btnCancelEmergency;
    private CountryCodePicker ccpEmergency;

    private TextView tvInfo;
    private SharedPreferences sharedPrefs;
    private CheckBox checkboxRead;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_additional_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        sharedPrefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        tvInfo = findViewById(R.id.tv_info);
        tvInfo.setVisibility(View.GONE);
        checkboxRead = findViewById(R.id.checkbox_read);

        Spinner spinnerBloodType = findViewById(R.id.spinner_blood_type);
        Spinner spinnerPregnancy = findViewById(R.id.spinner_pregnancy);
        Spinner spinnerInsurance = findViewById(R.id.spinner_insurance);

        setupSpinner(
                spinnerBloodType,
                new String[]{"Select blood type", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"},
                hasSelectedBlood
        );
        setupSpinner(
                spinnerPregnancy,
                new String[]{"Select an option", "Yes", "No"},
                hasSelectedPregnancy
        );
        setupSpinner(
                spinnerInsurance,
                new String[]{"Select an option", "Yes", "No"},
                hasSelectedInsurance
        );

        chipGroupDiseases = findViewById(R.id.chip_group_diseases);
        chipGroupDiseases.setVisibility(View.GONE);
        editTextDisease = findViewById(R.id.edit_text_disease);
        btnAddDisease = findViewById(R.id.btn_add_disease);

        chipGroupAllergies = findViewById(R.id.chip_group_allergies);
        chipGroupAllergies.setVisibility(View.GONE);
        editTextAllergy = findViewById(R.id.edit_text_allergy);
        btnAddAllergy = findViewById(R.id.btn_add_allergy);

        chipGroupEmergency = findViewById(R.id.chip_group_emergency_numbers);
        chipGroupEmergency.setVisibility(View.GONE);
        editTextEmergency = findViewById(R.id.edt_emergency_number);
        btnAddEmergency = findViewById(R.id.btn_add_emergency_number);

        layoutNewEmergency = findViewById(R.id.layout_new_emergency);
        edtEmergencyName = findViewById(R.id.edt_emergency_name);
        edtEmergencyNumberInput = findViewById(R.id.edt_emergency_number_input);
        btnConfirmEmergency = findViewById(R.id.btn_confirm_emergency);
        btnCancelEmergency = findViewById(R.id.btn_cancel_emergency);

        ccpEmergency = findViewById(R.id.ccp_emergency);

        TextView ccpEmergencyText = ccpEmergency.getTextView_selectedCountry();
        ccpEmergencyText.setTextColor(0xFF333333);
        ccpEmergency.setDialogBackgroundColor(0xFFFFFFFF);
        ccpEmergency.setOnCountryChangeListener(() ->
                ccpEmergencyText.setTextColor(0xFF69B8C2)
        );

        btnAddDisease.setOnClickListener(v ->
                addChip(editTextDisease.getText().toString(), chipGroupDiseases, editTextDisease));
        btnAddAllergy.setOnClickListener(v ->
                addChip(editTextAllergy.getText().toString(), chipGroupAllergies, editTextAllergy));
        btnAddEmergency.setOnClickListener(v -> {
            chipGroupEmergency.setVisibility(View.GONE);
            editTextEmergency.setVisibility(View.GONE);
            btnAddEmergency.setVisibility(View.GONE);
            layoutNewEmergency.setVisibility(View.VISIBLE);
        });

        btnConfirmEmergency.setOnClickListener(v -> {
            String name = edtEmergencyName.getText().toString().trim();
            String number = edtEmergencyNumberInput.getText().toString().trim();

            if (name.isEmpty() || number.isEmpty()) {
                tvInfo.setText("Please enter both name and number");
                tvInfo.setVisibility(View.VISIBLE);
                return;
            }
            String countryCode = ccpEmergency.getSelectedCountryCodeWithPlus();
            String fullNumber = countryCode + " " + number;
            if (countryCode.equals("+389") && !number.matches("^7\\d{7}$")) {
                tvInfo.setText("Invalid phone number.");
                tvInfo.setVisibility(View.VISIBLE);
                return;
            }
            tvInfo.setVisibility(View.GONE);
            addChip(name + ": " + fullNumber, chipGroupEmergency, editTextEmergency);

            edtEmergencyName.setText("");
            edtEmergencyNumberInput.setText("");
            layoutNewEmergency.setVisibility(View.GONE);
            editTextEmergency.setVisibility(View.VISIBLE);
            btnAddEmergency.setVisibility(View.VISIBLE);

            if (chipGroupEmergency.getChildCount() > 0) {
                chipGroupEmergency.setVisibility(View.VISIBLE);
            }
        });

        btnCancelEmergency.setOnClickListener(v -> {
            layoutNewEmergency.setVisibility(View.GONE);
            edtEmergencyName.setText("");
            edtEmergencyNumberInput.setText("");
            editTextEmergency.setVisibility(View.VISIBLE);
            btnAddEmergency.setVisibility(View.VISIBLE);
            if (chipGroupEmergency.getChildCount() > 0) {
                chipGroupEmergency.setVisibility(View.VISIBLE);
            }
        });

        findViewById(R.id.btn_continue).setOnClickListener(v -> {
            String bloodType = spinnerBloodType.getSelectedItem().toString();
            String pregnancyStatus = spinnerPregnancy.getSelectedItem().toString();
            String insuranceStatus = spinnerInsurance.getSelectedItem().toString();

            if (bloodType.equals("Select blood type") || pregnancyStatus.equals("Select an option") || insuranceStatus.equals("Select an option")) {
                tvInfo.setText("Please fill all required fields.");
                tvInfo.setVisibility(View.VISIBLE);
                return;
            }

            if (!checkboxRead.isChecked()) {
                return;
            }

            saveAdditionalInfo(spinnerBloodType, spinnerPregnancy, spinnerInsurance);
        });
    }

    private void saveAdditionalInfo(Spinner spinnerBloodType, Spinner spinnerPregnancy, Spinner spinnerInsurance) {
        String bloodType = spinnerBloodType.getSelectedItem().toString();
        String pregnancyStatus = spinnerPregnancy.getSelectedItem().toString();
        String insuranceStatus = spinnerInsurance.getSelectedItem().toString();

        String username = sharedPrefs.getString("username", null);
        if (username == null) {
            tvInfo.setText("User not logged in.");
            tvInfo.setVisibility(View.VISIBLE);
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> updates = new HashMap<>();
        updates.put("bloodType", bloodType);
        updates.put("pregnancyStatus", pregnancyStatus);
        updates.put("insuranceStatus", insuranceStatus);

        db.collection("PersonalInfo")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        for (var document : querySnapshot.getDocuments()) {
                            db.collection("PersonalInfo").document(document.getId())
                                    .update(updates)
                                    .addOnSuccessListener(aVoid -> {
                                        for (int i = 0; i < chipGroupAllergies.getChildCount(); i++) {
                                            Chip chip = (Chip) chipGroupAllergies.getChildAt(i);
                                            String allergy = chip.getText().toString();
                                            Map<String, Object> allergyData = new HashMap<>();
                                            allergyData.put("username", username);
                                            allergyData.put("allergy", allergy);
                                            db.collection("Allergies").add(allergyData);
                                        }
                                        for (int i = 0; i < chipGroupDiseases.getChildCount(); i++) {
                                            Chip chip = (Chip) chipGroupDiseases.getChildAt(i);
                                            String disease = chip.getText().toString();
                                            Map<String, Object> diseaseData = new HashMap<>();
                                            diseaseData.put("username", username);
                                            diseaseData.put("disease", disease);
                                            db.collection("ChronicDiseases").add(diseaseData);
                                        }
                                        for (int i = 0; i < chipGroupEmergency.getChildCount(); i++) {
                                            Chip chip = (Chip) chipGroupEmergency.getChildAt(i);
                                            String label = chip.getText().toString();
                                            String[] parts = label.split(":", 2);
                                            if (parts.length == 2) {
                                                String contactName = parts[0].trim();
                                                String contactNumber = parts[1].trim();
                                                Map<String, Object> contactData = new HashMap<>();
                                                contactData.put("username", username);
                                                contactData.put("name", contactName);
                                                contactData.put("number", contactNumber);
                                                db.collection("EmergencyContacts").add(contactData);
                                            }
                                        }
                                        startActivity(new Intent(InfoAdditionalActivity.this, MainUserActivity.class));
                                        finish();
                                    })
                                    .addOnFailureListener(e -> {
                                        tvInfo.setText("Failed to save info: " + e.getMessage());
                                        tvInfo.setVisibility(View.VISIBLE);
                                    });
                        }
                    } else {
                        tvInfo.setText("User data not found.");
                        tvInfo.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    tvInfo.setText("Error retrieving user info: " + e.getMessage());
                    tvInfo.setVisibility(View.VISIBLE);
                });
    }

    private void addChip(String text, ChipGroup chipGroup, EditText editText) {
        if (text.isEmpty()) return;

        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCloseIconVisible(true);
        chip.setCheckable(false);
        chip.setClickable(false);
        chip.setChipMinHeight(0f);
        chip.setEnsureMinTouchTargetSize(false);
        chip.setPadding(30, 15, 30, 15);
        chip.setChipBackgroundColorResource(R.color.olive_green);
        chip.setTextColor(getResources().getColor(android.R.color.white));
        chip.setCloseIconTintResource(android.R.color.white);
        chip.setTextSize(11f);

        chip.setOnCloseIconClickListener(v -> {
            chipGroup.removeView(chip);
            toggleChipGroupVisibility(chipGroup, editText);
        });

        chipGroup.addView(chip);
        editText.setText("");
        toggleChipGroupVisibility(chipGroup, editText);
    }

    private void toggleChipGroupVisibility(ChipGroup chipGroup, EditText editText) {
        if (chipGroup.getChildCount() == 0) {
            chipGroup.setVisibility(View.GONE);
            editText.setHintTextColor(0xFF333333);
        } else {
            chipGroup.setVisibility(View.VISIBLE);
            editText.setHintTextColor(0xFF69B8C2);
        }
    }

    private void setupSpinner(Spinner spinner, String[] values, final boolean[] hasSelectedFlag) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, values) {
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
                view.setTextColor(position == 0 && !hasSelectedFlag[0] ? 0xFF333333 : 0xFF69B8C2);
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

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                hasSelectedFlag[0] = position != 0;
                ((ArrayAdapter) spinner.getAdapter()).notifyDataSetChanged();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }
}
