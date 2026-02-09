package com.example.tracify.model;

import com.google.firebase.Timestamp;

public class UserModel {
    private String email;
    private String username;
    private String password;
    private Timestamp createdTimestamp;
    private String profilePicUrl;

    public String getProfilePicUrl() {
        return profilePicUrl;
    }

    public void setProfilePicUrl(String profilePicUrl) {
        this.profilePicUrl = profilePicUrl;
    }

    // **Default no-argument constructor (required for Firestore)**
    public UserModel() {
    }

    // **Constructor to initialize user fields**
    public UserModel(String email, String username, String password, Timestamp createdTimestamp) {
        this.email = email;
        this.username = username;
        this.password = password;
        this.createdTimestamp = createdTimestamp;
    }

    // **Getters and Setters**
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Timestamp getCreatedTimestamp() { return createdTimestamp; }
    public void setCreatedTimestamp(Timestamp createdTimestamp) { this.createdTimestamp = createdTimestamp; }
}
