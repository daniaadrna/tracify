package com.example.tracify.model;

import com.google.android.gms.maps.model.LatLng;
import com.google.firebase.Timestamp;

public class SharedLocation {
    private String userId;          // ID of the user who owns this location
    private String email;           // Email of the user who owns this location
    private double latitude;        // Current latitude position
    private double longitude;       // Current longitude position
    private Timestamp timestamp;         // When this location was last updated
    private boolean isSharing;      // Whether sharing is currently active

    // Empty constructor required for Firestore
    public SharedLocation() {}

    // Full constructor for convenience
    public SharedLocation(String userId, String email, double latitude,
                          double longitude, Timestamp timestamp, boolean isSharing) {
        this.userId = userId;
        this.email = email;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = timestamp;
        this.isSharing = isSharing;
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isSharing() {
        return isSharing;
    }

    public void setSharing(boolean sharing) {
        isSharing = sharing;
    }

    // Optional: Helper method to get as LatLng (useful for Google Maps)
    public LatLng getLatLng() {
        return new LatLng(latitude, longitude);
    }

    @Override
    public String toString() {
        return "SharedLocation{" +
                "userId='" + userId + '\'' +
                ", email='" + email + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", timestamp=" + timestamp +
                ", isSharing=" + isSharing +
                '}';
    }
}