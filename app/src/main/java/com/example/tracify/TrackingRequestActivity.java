package com.example.tracify;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.tracify.adapter.TrackingRequestAdapter;
import com.example.tracify.model.SharedLocation;
import com.example.tracify.model.TrackingLocation;
import com.example.tracify.model.TrackingRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackingRequestActivity extends AppCompatActivity implements TrackingRequestAdapter.OnRequestActionListener {

    private RecyclerView recyclerView;
    private TrackingRequestAdapter adapter;
    private List<TrackingRequest> requestList = new ArrayList<>();
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String currentUserId;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tracking_request);

        // Initialize Firebase instances
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUserId = auth.getCurrentUser().getUid();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Set up RecyclerView
        recyclerView = findViewById(R.id.requestRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TrackingRequestAdapter(requestList, this);
        recyclerView.setAdapter(adapter);

        // Load tracking requests
        loadTrackingRequests();
    }

    private void loadTrackingRequests() {
        db.collection("trackingRequests")
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    requestList.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        TrackingRequest request = new TrackingRequest();
                        request.setRequestId(doc.getId());
                        request.setRequesterId(doc.getString("requesterId"));
                        request.setRequesterEmail(doc.getString("requesterEmail"));
                        request.setReceiverId(doc.getString("receiverId"));
                        request.setReceiverEmail(doc.getString("receiverEmail"));
                        request.setStatus(doc.getString("status"));

                        requestList.add(request);
                    }
                    adapter.notifyDataSetChanged();

                    TextView emptyStateText = findViewById(R.id.emptyStateText);
                    if (requestList.isEmpty()) {
                        emptyStateText.setVisibility(TextView.VISIBLE);
                    } else {
                        emptyStateText.setVisibility(TextView.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load requests: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onAccept(TrackingRequest request) {
        db.collection("trackingRequests").document(request.getRequestId())
                .update("status", "accepted")
                .addOnSuccessListener(aVoid -> {
                    // For RECEIVER: Start tracking updates
                    addToTrackingLocation(request);

                    // Navigate to home
                    Intent intent = new Intent(this, homeActivity.class);
                    startActivity(intent);
                    finish();
                });
    }

    private void createTrackingSession(TrackingRequest request) {
        // Create a document in requester's trackingSessions collection
        Map<String, Object> trackingSession = new HashMap<>();
        trackingSession.put("targetId", request.getReceiverId());
        trackingSession.put("targetEmail", request.getReceiverEmail());
        trackingSession.put("timestamp", System.currentTimeMillis());
        trackingSession.put("isActive", true);

        db.collection("users").document(request.getRequesterId())
                .collection("TrackingLocation")
                .document(request.getReceiverId())
                .set(trackingSession)
                .addOnSuccessListener(aVoid -> {
                    // This will be handled by the requester's home activity
                });
    }

    private void addToTrackingLocation(TrackingRequest request) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    1);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                TrackingLocation trackingLocation = new TrackingLocation();
                trackingLocation.setUserId(currentUserId); // Tracked user's ID
                trackingLocation.setEmail(auth.getCurrentUser().getEmail()); // Tracked user's email
                trackingLocation.setLatitude(location.getLatitude());
                trackingLocation.setLongitude(location.getLongitude());
                trackingLocation.setTimestamp(Timestamp.now());
                trackingLocation.setActive(true);

                // Write to requester's TrackingLocation collection
                db.collection("users").document(request.getRequesterId())
                        .collection("TrackingLocation")
                        .document(currentUserId)
                        .set(trackingLocation)
                        .addOnSuccessListener(aVoid -> startLocationUpdates(request.getRequesterId()));
            }
        });
    }

    private void startLocationUpdates(String requesterId) {
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(5000);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest,
                    new LocationCallback() {
                        @Override
                        public void onLocationResult(LocationResult locationResult) {
                            if (locationResult != null) {
                                Location location = locationResult.getLastLocation();
                                if (location != null) {
                                    updateTrackingLocation(requesterId, location);
                                }
                            }
                        }
                    },
                    Looper.getMainLooper());
        }
    }

    private void updateTrackingLocation(String requesterId, Location location) {
        TrackingLocation trackingLocation = new TrackingLocation();
        trackingLocation.setUserId(currentUserId);
        trackingLocation.setEmail(auth.getCurrentUser().getEmail());
        trackingLocation.setLatitude(location.getLatitude());
        trackingLocation.setLongitude(location.getLongitude());
        trackingLocation.setTimestamp(Timestamp.now());
        trackingLocation.setActive(true);

        db.collection("users").document(requesterId)
                .collection("TrackingLocation")
                .document(currentUserId)
                .set(trackingLocation);
    }

    @Override
    public void onReject(TrackingRequest request) {
        // Update status to "rejected" in Firestore
        db.collection("trackingRequests").document(request.getRequestId())
                .update("status", "rejected")
                .addOnSuccessListener(aVoid -> {
                    // Remove from local list and update UI
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Request rejected from " + request.getRequesterEmail(), Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to reject request", Toast.LENGTH_SHORT).show();
                });
    }
}