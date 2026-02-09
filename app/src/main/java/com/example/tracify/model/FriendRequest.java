package com.example.tracify.model;

import java.util.Date;

public class FriendRequest {
    private String requestId;
    private String senderId;
    private String senderEmail;
    private String receiverEmail;
    private String status;
    private com.google.firebase.Timestamp timestamp; // Change from Date to Firebase Timestamp

    // Empty constructor required for Firestore
    public FriendRequest() {}

    // Getters and setters
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }
    public String getReceiverEmail() { return receiverEmail; }
    public void setReceiverEmail(String receiverEmail) { this.receiverEmail = receiverEmail; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    // Updated getter and setter for timestamp
    public com.google.firebase.Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(com.google.firebase.Timestamp timestamp) { this.timestamp = timestamp; }

    // Helper method to convert to Java Date if needed
    public Date getTimestampAsDate() {
        return timestamp != null ? timestamp.toDate() : null;
    }
}