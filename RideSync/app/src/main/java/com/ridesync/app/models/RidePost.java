package com.ridesync.app.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

/**
 * Model class representing a ride intent post in Firestore.
 * Maps directly to documents in the "ridePosts" collection.
 */
public class RidePost {

    @DocumentId
    private String id;
    private String userId;
    private String userName;
    private String userPhone;
    private String destination;
    @ServerTimestamp
    private Timestamp createdAt;
    private Timestamp expiresAt;
    private String status; // "active" or "inactive"
    private int vacantSeats = 1; // default 1 seat available

    // Required empty constructor for Firestore deserialization
    public RidePost() {}

    public RidePost(String userId, String userName, String userPhone,
                    String destination, Timestamp createdAt, Timestamp expiresAt,
                    String status, int vacantSeats) {
        this.userId = userId;
        this.userName = userName;
        this.userPhone = userPhone;
        this.destination = destination;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = status;
        this.vacantSeats = vacantSeats;
    }

    /**
     * Check if this post has expired based on current time.
     */
    public boolean isExpired() {
        if (expiresAt == null) return true;
        return Timestamp.now().compareTo(expiresAt) > 0;
    }

    /**
     * Check if this post is currently active (not expired and status is active).
     */
    public boolean isActive() {
        return "active".equals(status) && !isExpired();
    }

    /**
     * Get relative time string (e.g., "2 min ago", "just now").
     */
    public String getRelativeTime() {
        if (createdAt == null) return "just now";

        long diffMs = System.currentTimeMillis() - createdAt.toDate().getTime();
        long diffMins = diffMs / (1000 * 60);

        if (diffMins < 1) return "just now";
        if (diffMins == 1) return "1 min ago";
        if (diffMins < 60) return diffMins + " min ago";

        long diffHours = diffMins / 60;
        if (diffHours == 1) return "1 hour ago";
        return diffHours + " hours ago";
    }

    // --- Getters and Setters ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Timestamp expiresAt) { this.expiresAt = expiresAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getVacantSeats() { return vacantSeats; }
    public void setVacantSeats(int vacantSeats) { this.vacantSeats = vacantSeats; }
}
