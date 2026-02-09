package com.example.tracify.model;

public class Friend {
    private String userId = "";
    private String email = "";
    private String status = "pending"; // Default value


    // Constructors, getters, setters
    public Friend() {}

    public Friend(String userId, String email, String status) {
        this.userId = userId != null ? userId : "";
        this.email = email != null ? email : "";
        this.status = status != null ? status : "pending";
    }

    // Getters and setters with null checks
    public String getStatus() {
        return status != null ? status : "pending";
    }

    public void setStatus(String status) {
        this.status = status != null ? status : "pending";
    }

    // Getters and setters
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

}
