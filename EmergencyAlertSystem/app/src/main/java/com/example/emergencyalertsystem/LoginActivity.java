package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    EditText email, password;
    TextView signup, txtWarning;
    Button btn;
    AuthManager authManager;
    RadioButton userRadio, responderRadio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        email = findViewById(R.id.edt_email);
        password = findViewById(R.id.edt_password);
        signup = findViewById(R.id.txt_signup);
        btn = findViewById(R.id.btn_signin);
        txtWarning = findViewById(R.id.txt_warning);

        userRadio = findViewById(R.id.radio_user);
        responderRadio = findViewById(R.id.radio_responder);

        authManager = new AuthManager(this, txtWarning);
        authManager.setRadioButtons(userRadio, responderRadio);

        userRadio.setOnClickListener(v -> {
            userRadio.setChecked(true);
            responderRadio.setChecked(false);
        });

        responderRadio.setOnClickListener(v -> {
            responderRadio.setChecked(true);
            userRadio.setChecked(false);
        });

        signup.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));

        txtWarning.setText("");

        btn.setOnClickListener(v -> {
            String emailStr = email.getText().toString().trim();
            String passStr = password.getText().toString().trim();

            if (emailStr.isEmpty() || passStr.isEmpty()) {
                txtWarning.setText("All fields are required.");
            } else {
                FirebaseAuth.getInstance().signInWithEmailAndPassword(emailStr, passStr)
                        .addOnCompleteListener(this, task -> {
                            if (!task.isSuccessful()) {
                                authManager.handleAuthError(task.getException());
                                return;
                            }

                            String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                            authManager.saveTokenAfterLogin(userId);
                            authManager.loadUserProfile(userId);
                        });
            }
        });
    }
}
