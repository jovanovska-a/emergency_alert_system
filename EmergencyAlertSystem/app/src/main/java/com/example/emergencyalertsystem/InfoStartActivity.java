package com.example.emergencyalertsystem;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

public class InfoStartActivity extends AppCompatActivity {

    private static final int NOTIFICATION_REQUEST_CODE = 12;

    private CheckBox checkboxRead;
    private Button btnContinue;
    private ImageView btnLogout;
    private Toolbar toolbar;
    private TextView txt_welcome;
    SharedPreferences sharedPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_personal_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });



        toolbar = findViewById(R.id.include_toolbar);
        btnLogout = toolbar.findViewById(R.id.btn_logout);

        checkboxRead = findViewById(R.id.checkbox_read);
        btnContinue = findViewById(R.id.btn_continue);
        txt_welcome = findViewById(R.id.txt_welcome);
        sharedPrefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);

        btnContinue.setEnabled(false);
        checkboxRead.setOnCheckedChangeListener((buttonView, isChecked) -> btnContinue.setEnabled(isChecked));
        txt_welcome.setText("Welcome, " + sharedPrefs.getString("username", null));

        ensureNotificationPermission();

        btnContinue.setOnClickListener(v -> {

            Intent intent = new Intent(InfoStartActivity.this, InfoMainActivity.class);
            startActivity(intent);
            finish();
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                FirebaseAuth.getInstance().signOut();
                Intent intent = new Intent(InfoStartActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            }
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
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == NOTIFICATION_REQUEST_CODE) {
            android.util.Log.d("NOTIF_DEBUG",
                    "onRequestPermissionsResult len=" + grantResults.length +
                            " value=" + (grantResults.length > 0 ? grantResults[0] : "none"));

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            }
        }
    }
}
