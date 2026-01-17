package com.example.emergencyalertsystem;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.HashMap;
import java.util.Map;

public class MyFirebaseMessagingService extends FirebaseMessagingService {
    private static final String CHANNEL_ID = "alerts_channel";
    private static int notificationIdCounter = 1;

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        Map<String, String> data = remoteMessage.getData();

        String category = data.get("category");
        String msgType  = data.get("alertType");
        if (msgType == null) {
            msgType = data.get("incidentType");
        }

        if (currentUser == null) {
            showNotification(remoteMessage);
            return;
        }

        if ("incident".equalsIgnoreCase(category)) {
            showNotification(remoteMessage);
            return;
        }

        if (!"alert".equalsIgnoreCase(category)) {
            showNotification(remoteMessage);
            return;
        }

        if (msgType == null) {
            showNotification(remoteMessage);
            return;
        }

        String finalMsgType = msgType;
        FirebaseFirestore.getInstance()
                .collection("Users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        showNotification(remoteMessage);
                        return;
                    }

                    String userEmergency = doc.getString("emergency");
                    if (userEmergency != null && !userEmergency.equalsIgnoreCase(finalMsgType)) {
                        return;
                    }

                    showNotification(remoteMessage);
                })
                .addOnFailureListener(e -> {
                    showNotification(remoteMessage);
                });
    }

    private void showNotification(RemoteMessage remoteMessage) {
        Map<String, String> data = remoteMessage.getData();
        String title = data.getOrDefault("title", "Emergency Alert");
        String body = data.getOrDefault("body", "Tap to view");

        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Emergency Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            nm.createNotificationChannel(channel);
        }

        Intent intent;
        String incidentId = data.get("incidentId");

        if (incidentId != null && !incidentId.isEmpty()) {
            intent = new Intent(this, IncidentActivity.class);
            intent.putExtra("incidentId", incidentId);
        } else {
            intent = new Intent(this, IncidentsActivity.class);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                notificationIdCounter,
                intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.emergency)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        nm.notify(notificationIdCounter++, builder.build());
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);

        getSharedPreferences("FCM", MODE_PRIVATE)
                .edit().putString("lastFcmToken", token).apply();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            saveTokenToFirestore(user.getUid(), token);
        }
    }

    public static void saveTokenToFirestore(String uid, String token) {
        Map<String, Object> data = new HashMap<>();
        data.put("fcmToken", token);
        data.put("updatedAt", Timestamp.now());

        FirebaseFirestore.getInstance()
                .collection("Users")
                .document(uid)
                .set(data, SetOptions.merge());
    }
}
