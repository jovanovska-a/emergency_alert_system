package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    EditText email, username, password, confirm_password;
    TextView signin, txtWarning;
    Button btn;
    FirebaseFirestore db;
    AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        email = findViewById(R.id.edt_email);
        username = findViewById(R.id.edt_username);
        password = findViewById(R.id.edt_password);
        confirm_password = findViewById(R.id.edt_confirm_password);
        signin = findViewById(R.id.txt_signin);
        txtWarning = findViewById(R.id.txt_warning);
        btn = findViewById(R.id.btn_signup);
        db = FirebaseFirestore.getInstance();
        authManager = new AuthManager(this, txtWarning);

        signin.setOnClickListener(view -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });

        btn.setOnClickListener(view -> {
            String emailStr = email.getText().toString().trim();
            String usernameStr = username.getText().toString().trim();
            String passwordStr = password.getText().toString().trim();
            String confirmPasswordStr = confirm_password.getText().toString().trim();

            txtWarning.setText("");
            String passwordPattern = "^(?=.*[0-9])(?=.*[!@#$%^&*()_+=<>?/.,;:'\"{}\\[\\]-]).{8,}$";

            if (emailStr.isEmpty() || usernameStr.isEmpty() || passwordStr.isEmpty() || confirmPasswordStr.isEmpty()) {
                txtWarning.setText("All fields are required.");
            } else if (!Patterns.EMAIL_ADDRESS.matcher(emailStr).matches()) {
                txtWarning.setText("Please enter a valid email address.");
            } else if (!passwordStr.equals(confirmPasswordStr)) {
                txtWarning.setText("Passwords do not match.");
            } else if (!passwordStr.matches(passwordPattern)) {
                txtWarning.setText("Your password needs at least 8 characters, a number, and a special symbol.");
            } else {
                checkIfUsernameExistsAndRegister(usernameStr, emailStr, passwordStr);
            }
        });
    }

    private void checkIfUsernameExistsAndRegister(String username, String email, String password) {
        db.collection("Users")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        txtWarning.setText("This username is already taken.");
                    } else {
                        registerUser(email, password, username);
                    }
                })
                .addOnFailureListener(e -> txtWarning.setText("Failed to check username."));
    }

    private void registerUser(String email, String password, String username) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                        Map<String, Object> userMap = new HashMap<>();
                        userMap.put("email", email);
                        userMap.put("username", username);
                        userMap.put("type", "User");
                        userMap.put("emergency", "none");
                        userMap.put("isFirstLaunch", true);

                        db.collection("Users").document(userId)
                                .set(userMap)
                                .addOnSuccessListener(unused -> {
                                    authManager.saveTokenAfterLogin(userId);
                                    authManager.loadUserProfile(userId);
                                })
                                .addOnFailureListener(e -> txtWarning.setText("Failed to save user data."));
                    } else {
                        if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                            txtWarning.setText("An account with this email already exists.");
                        } else {
                            txtWarning.setText("Registration failed: " + task.getException().getMessage());
                        }
                    }
                });
    }
}
