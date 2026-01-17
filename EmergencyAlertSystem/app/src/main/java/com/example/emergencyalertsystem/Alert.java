package com.example.emergencyalertsystem;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Alert {
    private String id;
    private String username;
    private String type;
    private String status;
    private String location;
    private long timestamp;
    private String fullName;
    private String acceptedBy;
    private String acceptedByFullName;

    public Alert() {
    }

    public Alert(String id, String username, String type, String status,
                 String location, long timestamp) {
        this.id = id;
        this.username = username;
        this.type = type;
        this.status = status;
        this.location = location;
        this.timestamp = timestamp;
    }

    public static Alert fromDocument(DocumentSnapshot doc) {
        Alert a = new Alert();
        a.id = doc.getId();
        a.username = doc.getString("username");
        a.type = doc.getString("type");
        a.status = doc.getString("status");
        a.location = doc.getString("location");

        Object rawTs = doc.get("timestamp");
        if (rawTs instanceof Long) {
            a.timestamp = (Long) rawTs;
        } else if (rawTs instanceof Timestamp) {
            a.timestamp = ((Timestamp) rawTs).toDate().getTime();
        } else {
            a.timestamp = 0L;
        }

        a.fullName = doc.getString("fullName");
        a.acceptedBy = doc.getString("acceptedBy");
        a.acceptedByFullName = doc.getString("acceptedByFullName");

        return a;
    }

    public String getId()                 { return id; }
    public String getUsername()           { return username; }
    public String getType()               { return type; }
    public String getStatus()             { return status; }
    public String getLocation()           { return location; }
    public long   getTimestamp()          { return timestamp; }
    public String getFullName()           { return fullName; }
    public String getAcceptedBy()         { return acceptedBy; }
    public String getAcceptedByFullName() { return acceptedByFullName; }

    public void setId(String id)                          { this.id = id; }
    public void setUsername(String username)             { this.username = username; }
    public void setType(String type)                     { this.type = type; }
    public void setStatus(String status)                 { this.status = status; }
    public void setLocation(String location)             { this.location = location; }
    public void setTimestamp(long timestamp)             { this.timestamp = timestamp; }
    public void setFullName(String fullName)             { this.fullName = fullName; }
    public void setAcceptedBy(String acceptedBy)         { this.acceptedBy = acceptedBy; }
    public void setAcceptedByFullName(String fullName)   { this.acceptedByFullName = fullName; }

    public String getFormattedTimestamp() {
        if (timestamp <= 0) return "";
        Date d = new Date(timestamp);
        SimpleDateFormat sdf =
                new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        return sdf.format(d);
    }
}
