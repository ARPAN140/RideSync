package com.ridesync.app.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

/**
 * Model class representing a user in Firestore.
 * Maps directly to documents in the "users" collection.
 */
public class User {

    @DocumentId
    private String id;
    private String name;
    private String email;
    private String phone;
    private String branch;  // optional
    private String year;    // optional
    private int rideCount;  // trust indicator
    @ServerTimestamp
    private Timestamp createdAt;

    // Required empty constructor for Firestore deserialization
    public User() {}

    public User(String name, String email, String phone, String branch, String year) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.branch = branch;
        this.year = year;
        this.rideCount = 0;
    }

    /**
     * Get display label for trust indicator.
     */
    public String getTrustLabel() {
        if (rideCount == 0) return "New";
        if (rideCount < 5) return rideCount + " rides";
        if (rideCount < 20) return "Regular";
        return "Veteran";
    }

    /**
     * Get initials from the user's name for avatar placeholder.
     */
    public String getInitials() {
        if (name == null || name.isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        return ("" + parts[0].charAt(0)).toUpperCase();
    }

    // --- Getters and Setters ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    public String getYear() { return year; }
    public void setYear(String year) { this.year = year; }

    public int getRideCount() { return rideCount; }
    public void setRideCount(int rideCount) { this.rideCount = rideCount; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
