package com.example.emergencyalertsystem;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Incident {
    private String id;
    private String title;
    private String description;
    private String location;
    private Timestamp timestamp;
    private List<String> imageUrls = new ArrayList<>();
    private String incidentType;
    private String username;

    public Incident() {}

    public Incident(String id, String title, String description, String location, Timestamp timestamp,
                    List<String> imageUrls, String incidentType, String username) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.location = location;
        this.timestamp = timestamp;
        this.imageUrls = (imageUrls != null) ? imageUrls : new ArrayList<>();
        this.incidentType = incidentType;
        this.username = username;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public Timestamp getTimestamp() { return timestamp; }
    public List<String> getImageUrls() { return (imageUrls != null) ? imageUrls : new ArrayList<>(); }
    public String getIncidentType() { return incidentType; }
    public String getUsername() { return username; }

    public void setId(String id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setLocation(String location) { this.location = location; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
    public void setImageUrls(List<String> imageUrls) {
        this.imageUrls = (imageUrls != null) ? imageUrls : new ArrayList<>();
    }
    public void setIncidentType(String incidentType) { this.incidentType = incidentType; }
    public void setUsername(String username) { this.username = username; }
}
