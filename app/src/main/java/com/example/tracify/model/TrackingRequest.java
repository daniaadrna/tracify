package com.example.tracify.model;

import com.google.firebase.database.PropertyName;

public class TrackingRequest {
    private String requestId;
    private String requesterId;
    @PropertyName("requester_email")
    private String requesterEmail;
    private String receiverId;
    @PropertyName("receiver_email")
    private String receiverEmail;
    private String status; // "pending", "accepted", "rejected"

    public TrackingRequest() {
        String requesterEmail = "";  // Default empty string
        String receiverEmail = "";
    }

    // Getters and Setters
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getRequesterId() { return requesterId; }
    public void setRequesterId(String requesterId) { this.requesterId = requesterId; }

    @PropertyName("requester_email")
    public String getRequesterEmail() { return requesterEmail; }
    @PropertyName("requester_email")
    public void setRequesterEmail(String requesterEmail) { this.requesterEmail = requesterEmail; }

    public String getReceiverId() { return receiverId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }

    @PropertyName("receiver_email")
    public String getReceiverEmail() { return receiverEmail; }
    @PropertyName("receiver_email")
    public void setReceiverEmail(String receiverEmail) { this.receiverEmail = receiverEmail; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}