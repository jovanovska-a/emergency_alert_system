package com.example.emergencyalertsystem;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.RadioButton;
import android.widget.TextView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class AuthManager {
    private static final String TAG = "AuthManager";
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final SharedPreferences sharedPrefs;
    private final Activity activity;
    private TextView txtWarning;
    private RadioButton userRadio;
    private RadioButton responderRadio;

    public AuthManager(Activity activity, TextView txtWarning) {
        this.activity = activity;
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
        this.sharedPrefs = activity.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        this.txtWarning = txtWarning;
    }

    public void setRadioButtons(RadioButton userRadio, RadioButton responderRadio) {
        this.userRadio = userRadio;
        this.responderRadio = responderRadio;
    }

    public void saveTokenAfterLogin(String uid) {
        SharedPreferences fcmPrefs = activity.getSharedPreferences("FCM", Context.MODE_PRIVATE);
        String token = fcmPrefs.getString("lastFcmToken", null);
        if (token == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("fcmToken", token);
        data.put("updatedAt", Timestamp.now());

        db.collection("Users")
                .document(uid)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(v -> Log.d(TAG, "✅ FCM token linked"))
                .addOnFailureListener(e -> Log.e(TAG, "❌ Failed to save token", e));
    }

    public void loadUserProfile(String userId) {
        db.collection("Users")
                .document(userId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        setWarning("User record not found.");
                        return;
                    }

                    String username = doc.getString("username");
                    sharedPrefs.edit().putString("username", username).apply();

                    String type = doc.getString("type");
                    Boolean first = doc.getBoolean("isFirstLaunch");
                    boolean isFirstLaunch = (first == null) || first;

                    if (userRadio == null || responderRadio == null) {
                        routeUserByType(type, isFirstLaunch, userId);
                        return;
                    }

                    boolean selectedResponder = responderRadio.isChecked();
                    String expectedRole = "Responder".equalsIgnoreCase(type) ? "Responder" : "User";
                    String selectedRole = selectedResponder ? "Responder" : "User";

                    if (!expectedRole.equals(selectedRole)) {
                        setWarning("Please select the correct role for this account.");
                        return;
                    }

                    routeUserByType(type, isFirstLaunch, userId);
                })
                .addOnFailureListener(e -> setWarning("There was a problem signing in."));
    }

    private void routeUserByType(String type, boolean isFirstLaunch, String userId) {
        if ("Responder".equalsIgnoreCase(type)) {
            handleResponderFlow(userId, isFirstLaunch);
        } else {
            handleUserFlow(userId, isFirstLaunch);
        }
    }

    private void handleResponderFlow(String userId, boolean isFirstLaunch) {
        Intent intent = isFirstLaunch
                ? new Intent(activity, NavigationRespondersActivity.class)
                : new Intent(activity, MainResponderActivity.class);

        if (isFirstLaunch) {
            db.collection("Users").document(userId).update("isFirstLaunch", false);
        }

        activity.startActivity(intent);
        activity.finish();
    }

    private void handleUserFlow(String userId, boolean isFirstLaunch) {
        if (isFirstLaunch) {
            db.collection("Users").document(userId).update("isFirstLaunch", false);
            activity.startActivity(new Intent(activity, NavigationActivity.class));
            activity.finish();
        } else {
            routeUserByPersonalInfo(userId);
        }
    }

    private void routeUserByPersonalInfo(String uid) {
        db.collection("PersonalInfo")
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    Intent intent = doc.exists()
                            ? new Intent(activity, MainUserActivity.class)
                            : new Intent(activity, InfoStartActivity.class);
                    activity.startActivity(intent);
                    activity.finish();
                })
                .addOnFailureListener(e -> {
                    activity.startActivity(new Intent(activity, GetStartedActivity.class));
                    activity.finish();
                });
    }

    public void handleAuthError(Exception exception) {
        if (exception instanceof FirebaseAuthInvalidUserException ||
                exception instanceof FirebaseAuthInvalidCredentialsException) {
            setWarning("Incorrect email or password.");
        } else {
            setWarning("Something went wrong. Please try again later.");
        }
    }

    private void setWarning(String message) {
        if (txtWarning != null) {
            activity.runOnUiThread(() -> txtWarning.setText(message));
        }
    }

    public interface PostAuthCallback {
        void onComplete(String userId);
    }
}
