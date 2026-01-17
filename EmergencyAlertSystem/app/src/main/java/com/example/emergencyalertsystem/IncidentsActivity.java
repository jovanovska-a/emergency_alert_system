package com.example.emergencyalertsystem;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class IncidentsActivity extends AppCompatActivity {

    private RecyclerView rvIncidents;
    private IncidentAdapter incidentAdapter;
    private List<Incident> incidentsList = new ArrayList<>();
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_accidents);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        rvIncidents = findViewById(R.id.rv_incidents);
        rvIncidents.setLayoutManager(new LinearLayoutManager(this));
        rvIncidents.setHasFixedSize(true);
        rvIncidents.setItemViewCacheSize(20);

        incidentAdapter = new IncidentAdapter(this, incidentsList, incident -> {
            Intent intent = new Intent(IncidentsActivity.this, IncidentActivity.class);
            intent.putExtra("incidentId", incident.getId());
            startActivity(intent);
        });
        rvIncidents.setAdapter(incidentAdapter);

        loadIncidentsFromFirestore();
    }

    private void loadIncidentsFromFirestore() {
        db.collection("Incidents")
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        incidentsList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Incident incident = document.toObject(Incident.class);
                            incident.setId(document.getId());
                            incidentsList.add(incident);
                        }
                        incidentAdapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(this, "Failed to load incidents.", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
