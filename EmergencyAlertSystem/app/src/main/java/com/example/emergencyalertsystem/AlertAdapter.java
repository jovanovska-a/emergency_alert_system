package com.example.emergencyalertsystem;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.List;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.ViewHolder> {

    private final List<Alert> alertList;
    private final MainResponderActivity activity;
    private final String responderEmergency;

    public AlertAdapter(List<Alert> alertList,
                        MainResponderActivity activity,
                        String responderEmergency) {
        this.alertList = alertList;
        this.activity = activity;
        this.responderEmergency = responderEmergency;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alert, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Alert alert = alertList.get(position);

        String type = alert.getType() != null ? alert.getType() : "";
        holder.tvAlertType.setText(type);

        if (type.equalsIgnoreCase("Fire")) {
            holder.tvAlertType.setTextColor(0xFFC51639);
        } else if (type.equalsIgnoreCase("Medical")) {
            holder.tvAlertType.setTextColor(0xFF2196F3);
        } else if (type.equalsIgnoreCase("Police") || type.equalsIgnoreCase("Crime")) {
            holder.tvAlertType.setTextColor(0xFF0D47A1);
        } else {
            holder.tvAlertType.setTextColor(0xFF333333);
        }

        String ts = alert.getFormattedTimestamp();
        holder.tvAlertTimestamp.setText(ts != null ? ts : "");
        holder.tvAlertLocation.setText(alert.getLocation() != null ? alert.getLocation() : "");

        // Safe username handling - no mutation after bind
        String displayName = alert.getFullName() != null && !alert.getFullName().isEmpty()
                ? alert.getFullName() : (alert.getUsername() != null ? alert.getUsername() : "");
        holder.tvAlertUsername.setText(displayName);

        int iconRes;
        if (type.equalsIgnoreCase("Fire")) {
            iconRes = R.drawable.firefighter;
        } else if (type.equalsIgnoreCase("Medical")) {
            iconRes = R.drawable.doctor;
        } else if (type.equalsIgnoreCase("Police") || type.equalsIgnoreCase("Crime")) {
            iconRes = R.drawable.policeman;
        } else {
            iconRes = R.drawable.other;
        }
        holder.ivAlertIcon.setImageResource(iconRes);

        String alertType = alert.getType() != null ? alert.getType().toLowerCase() : "";
        String responderType = responderEmergency != null ? responderEmergency.toLowerCase() : "";
        boolean isMatched = !alertType.isEmpty() && alertType.equals(responderType);

        updateButtonState(holder.btnAccept, alert.getStatus(), isMatched);

        // Safe click handlers - revalidate everything
        holder.btnAccept.setOnClickListener(v -> {
            int currPos = holder.getAdapterPosition();
            if (currPos == RecyclerView.NO_POSITION || currPos >= alertList.size()) return;

            Alert currAlert = alertList.get(currPos);  // Fresh from current list
            if (currAlert.getId() == null || !currAlert.getType().toLowerCase().equals(responderType)) {
                return;
            }
            acceptAlert(currPos, currAlert);
        });

        holder.itemView.setOnClickListener(v -> {
            int currPos = holder.getAdapterPosition();
            if (currPos == RecyclerView.NO_POSITION || currPos >= alertList.size()) return;

            Alert currAlert = alertList.get(currPos);
            if (!currAlert.getType().toLowerCase().equals(responderType)) return;

            Intent intent = new Intent(activity, ProfileActivity.class);
            intent.putExtra("username", currAlert.getUsername());
            intent.putExtra("alertId", currAlert.getId());
            activity.startActivity(intent);
        });
    }

    private void updateButtonState(MaterialButton button, String status, boolean isMatched) {
        if (!isMatched) {
            button.setEnabled(false);
            button.setAlpha(0.5f);
            button.setText("Wrong type");
            button.setBackgroundTintList(ColorStateList.valueOf(0xFF9E9E9E));  // Disabled gray
            return;
        }

        button.setEnabled(true);
        button.setAlpha(1f);
        if (status != null && status.equalsIgnoreCase("Accepted")) {
            button.setText("Accepted");
            button.setBackgroundTintList(ColorStateList.valueOf(0xFF4CAF50)); // green
        } else {
            button.setText("Accept");
            button.setBackgroundTintList(ColorStateList.valueOf(0xFFC51639)); // red
        }
    }

    private void acceptAlert(int position, Alert alert) {
        if (alert.getId() == null) {
            Toast.makeText(activity, "Missing document ID", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.runTransaction(transaction -> {
            DocumentReference alertRef = db.collection("Alerts").document(alert.getId());
            com.google.firebase.firestore.DocumentSnapshot snapshot = transaction.get(alertRef);

            String currentStatus = snapshot.getString("status");
            if (currentStatus != null && currentStatus.equalsIgnoreCase("Accepted")) {
                throw new IllegalStateException("Already accepted by someone else");
            }

            transaction.update(alertRef, "status", "Accepted",
                    "acceptedBy", FirebaseAuth.getInstance().getCurrentUser().getUid());
            return null;
        }).addOnSuccessListener(unused -> {
            Toast.makeText(activity, "Alert accepted successfully", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            String errorMsg = "Failed to accept alert";
            if (e.getMessage().contains("Already accepted")) {
                errorMsg = "Alert was taken by another responder";
            }
            Toast.makeText(activity, errorMsg, Toast.LENGTH_SHORT).show();
        });
    }


    @Override
    public int getItemCount() {
        return alertList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAlertType, tvAlertTimestamp, tvAlertUsername, tvAlertLocation;
        MaterialButton btnAccept;
        ImageView ivAlertIcon;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAlertType = itemView.findViewById(R.id.tv_alert_type);
            tvAlertTimestamp = itemView.findViewById(R.id.tv_alert_timestamp);
            tvAlertUsername = itemView.findViewById(R.id.tv_alert_username);
            tvAlertLocation = itemView.findViewById(R.id.tv_alert_location);
            btnAccept = itemView.findViewById(R.id.btn_accept);
            ivAlertIcon = itemView.findViewById(R.id.iv_alert_icon);
        }
    }
}
