package com.example.tracify.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;

public class TrackingLocation {
    private String userId;
    private String email;
    private double latitude;
    private double longitude;
    @ServerTimestamp
    private Timestamp timestamp;
    private boolean isActive;
    private String sessionId;  // To link with tracking session

    // Empty constructor required for Firestore
    public TrackingLocation() {
    }

    public TrackingLocation(String userId, String email, double latitude,
                            double longitude, boolean isActive, String sessionId) {
        this.userId = userId;
        this.email = email;
        this.latitude = latitude;
        this.longitude = longitude;
        this.isActive = isActive;
        this.sessionId = sessionId;
    }

    // Getters and Setters with PropertyName annotations for Firestore field mapping
    @PropertyName("userId")
    public String getUserId() {
        return userId;
    }

    @PropertyName("userId")
    public void setUserId(String userId) {
        this.userId = userId;
    }

    @PropertyName("email")
    public String getEmail() {
        return email;
    }

    @PropertyName("email")
    public void setEmail(String email) {
        this.email = email;
    }

    @PropertyName("latitude")
    public double getLatitude() {
        return latitude;
    }

    @PropertyName("latitude")
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    @PropertyName("longitude")
    public double getLongitude() {
        return longitude;
    }

    @PropertyName("longitude")
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    @PropertyName("timestamp")
    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    @PropertyName("timestamp")
    public Timestamp getTimestamp() {
        return timestamp;
    }

    @PropertyName("isActive")
    public boolean isActive() {
        return isActive;
    }

    @PropertyName("isActive")
    public void setActive(boolean active) {
        isActive = active;
    }

    @PropertyName("sessionId")
    public String getSessionId() {
        return sessionId;
    }

    @PropertyName("sessionId")
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    @Override
    public String toString() {
        return "TrackingLocation{" +
                "userId='" + userId + '\'' +
                ", email='" + email + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", timestamp=" + timestamp +
                ", isActive=" + isActive +
                ", sessionId='" + sessionId + '\'' +
                '}';
    }
}