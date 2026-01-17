package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

public class GetStartedActivity extends AppCompatActivity {

    private static final String TAG = "Seeder";

    Button startButton;
    FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_get_started);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        startButton = findViewById(R.id.startButton);
        db = FirebaseFirestore.getInstance();

        checkUsersAndSeedResponders();

        startButton.setOnClickListener(v -> {
            FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
            if (current == null) {
                startActivity(new Intent(GetStartedActivity.this, LoginActivity.class));
            } else {
                routeLoggedInUser(current.getUid());
            }
        });
    }

    private void checkUsersAndSeedResponders() {
        db.collection("Users")
                .limit(1)
                .get()
                .addOnSuccessListener((QuerySnapshot snapshot) -> {
                    if (snapshot.isEmpty()) {
                        createDefaultResponders();
                    }
                })
                .addOnFailureListener(e ->
                        Log.e(TAG, "Failed to read Users collection", e));
    }

    private void routeLoggedInUser(String uid) {
        db.collection("Users").document(uid)
                .get()
                .addOnSuccessListener(userSnap -> {
                    if (!userSnap.exists()) {
                        startActivity(new Intent(GetStartedActivity.this, MainUserActivity.class));
                        return;
                    }

                    String type = userSnap.getString("type");
                    Boolean first = userSnap.getBoolean("isFirstLaunch");
                    boolean isFirstLaunch = (first == null) || first;

                    if ("Responder".equalsIgnoreCase(type)) {
                        startActivity(new Intent(GetStartedActivity.this, MainResponderActivity.class));
                    } else {
                        if (isFirstLaunch) {
                            startActivity(new Intent(GetStartedActivity.this, NavigationActivity.class));
                            db.collection("Users").document(uid)
                                    .update("isFirstLaunch", false);
                        } else {
                            checkPersonalInfoAndRoute(uid);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        startActivity(new Intent(GetStartedActivity.this, MainUserActivity.class))
                );
    }

    private void checkPersonalInfoAndRoute(String uid) {
        db.collection("PersonalInfo").document(uid)
                .get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (doc.exists()) {
                        startActivity(new Intent(GetStartedActivity.this, MainUserActivity.class));
                    } else {
                        startActivity(new Intent(GetStartedActivity.this, InfoStartActivity.class));
                    }
                })
                .addOnFailureListener(e ->
                        startActivity(new Intent(GetStartedActivity.this, MainUserActivity.class))
                );
    }

    private void createDefaultResponders() {
        FirebaseAuth.getInstance().signOut();

        String[][] responders = new String[][]{
                {"medic@emergency.com",  "medic123!",  "MedicOne",  "medical"},
                {"police@emergency.com", "crime123!",  "PoliceOne", "police"},
                {"fire@emergency.com",   "fire123!",   "FireOne",   "fire"}
        };

        createResponderSequential(0, responders);
    }

    private void createResponderSequential(int index, String[][] responders) {
        if (index >= responders.length) {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(GetStartedActivity.this, LoginActivity.class));
            finish();
            return;
        }

        String email = responders[index][0];
        String password = responders[index][1];
        String username = responders[index][2];
        String emergencyType = responders[index][3];

        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseFirestore localDb = FirebaseFirestore.getInstance();

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener((AuthResult authResult) -> {
                    String uid = authResult.getUser().getUid();

                    ResponderModel responder = new ResponderModel(
                            email,
                            username,
                            "Responder",
                            emergencyType,
                            true
                    );

                    localDb.collection("Users").document(uid)
                            .set(responder)
                            .addOnSuccessListener(aVoid -> {
                                createResponderSequential(index + 1, responders);
                            })
                            .addOnFailureListener(e -> {
                                createResponderSequential(index + 1, responders);
                            });
                })
                .addOnFailureListener(e -> {
                    createResponderSequential(index + 1, responders);
                });
    }

    public static class ResponderModel {
        public String email;
        public String username;
        public String type;
        public String emergency;
        public boolean isFirstLaunch;

        public ResponderModel() { }

        public ResponderModel(String email,
                              String username,
                              String type,
                              String emergency,
                              boolean isFirstLaunch) {
            this.email = email;
            this.username = username;
            this.type = type;
            this.emergency = emergency;
            this.isFirstLaunch = isFirstLaunch;
        }
    }
}
