package com.example.tracify;

import static androidx.core.view.GravityCompat.*;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.tracify.model.Friend;
import com.example.tracify.model.SharedLocation;
import com.example.tracify.model.TrackingLocation;
import com.example.tracify.model.TrackingRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.google.type.Date;
import com.google.firebase.Timestamp;

import androidx.core.app.ActivityCompat;
import android.content.pm.PackageManager;
import android.Manifest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class homeActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private FirebaseAuth auth; // Firebase Authentication instance
    private FirebaseFirestore db;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private String currentUserId;
    private List<Friend> myCircleFriends = new ArrayList<>();
    private Button trackButton;
    private Button shareButton;
    private boolean isSharing = false;
    private TextView sharingStatusText;
    private String currentTrackerId;
    private String currentTrackerEmail;
    private String currentTrackingEmail;
    private boolean TrackLocation = false;
    private ListenerRegistration sharedLocationListener;
    private LocationCallback locationCallback;
    private boolean shouldSendLocationUpdates = true;
    private String currentTrackingId;
    private ListenerRegistration trackingListener;
    private LinearLayout bottomButtonLayout;
    private TextView trackingStatusText;
    private TextView topStatusText;
    private LocationCallback callback;
    private QueryDocumentSnapshot[] queryDocumentSnapshots;
    private LocationRequest locationRequest;
    private boolean isLocationUpdatesActive = false;
    private ListenerRegistration friendRequestListener;

    @SuppressLint({"MissingInflatedId", "WrongViewCast"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        locationRequest = LocationRequest.create();
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(5000);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        locationRequest.setSmallestDisplacement(10);

        // Initialize DrawerLayout
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.navigation_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Initialize Firebase Authentication
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUserId = auth.getCurrentUser().getUid();

        loadMyCircleFriends();

        // Menu Button
        findViewById(R.id.menu_button).setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(findViewById(R.id.navigation_view))) {
                drawerLayout.closeDrawer(findViewById(R.id.navigation_view));
            } else {
                drawerLayout.openDrawer(findViewById(R.id.navigation_view));
            }
        });

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Initialize map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map_fragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(new OnMapReadyCallback() {
                @Override
                public void onMapReady(@NonNull GoogleMap googleMap) {
                    mMap = googleMap;
                    enableUserLocation();
                }
            });
        }

        shareButton = findViewById(R.id.share_button);
        shareButton.setOnClickListener(v -> {
            if (isSharing) {
                toggleSharingState(); // Show stop confirmation
            } else {
                showShareDialog(); // Show friend selection only when starting
            }
        });

        trackButton = findViewById(R.id.track_button);
        trackButton.setOnClickListener(v -> {
            if (TrackLocation) {
                stopTracking();
            } else {
                showTrackDialog();
            }
        });

        bottomButtonLayout = findViewById(R.id.bottom_button_layout);

        ImageButton notificationButton = findViewById(R.id.notification_button);
        notificationButton.setOnClickListener(v -> showTrackingRequestDialog());

        sharingStatusText = findViewById(R.id.sharingStatusText);
        topStatusText = findViewById(R.id.topStatusText);
        trackingStatusText = findViewById(R.id.trackingStatusText);

        if (getIntent().hasExtra("trackerEmail") && getIntent().hasExtra("isSharing")) {
            currentTrackerEmail = getIntent().getStringExtra("trackerEmail");
            isSharing = getIntent().getBooleanExtra("isSharing", false);
            updateSharingUI();
        }

        listenToSharedLocations();
        listenForAcceptedRequests();
        listenForTrackingEnablement();
        listenForPendingTrackingRequests();
        listenForFriendRequests();

    }

    private void showFriendRequestNotification() {
        Snackbar snackbar = Snackbar.make(
                findViewById(android.R.id.content),
                "You have a friend request.",
                Snackbar.LENGTH_INDEFINITE
        );

        // Configure to appear below status bar
        View view = snackbar.getView();
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        params.gravity = Gravity.TOP;

        // Add top margin to position below status bar
        int statusBarHeight = getStatusBarHeight();
        params.topMargin = statusBarHeight + dpToPx(8); // 8dp extra padding

        view.setLayoutParams(params);
        view.setBackgroundColor(ContextCompat.getColor(this, R.color.blue2));

        snackbar.setAction("View", v -> {
            startActivity(new Intent(this, FriendRequestActivity.class));
            snackbar.dismiss();
        });
        snackbar.show();
    }

    private void listenForFriendRequests() {
        if (friendRequestListener != null) friendRequestListener.remove();

        friendRequestListener = db.collection("friendRequests")
                .whereEqualTo("receiverEmail", auth.getCurrentUser().getEmail())
                .whereEqualTo("status", "pending")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;

                    if (!snapshots.isEmpty()) {
                        runOnUiThread(this::showFriendRequestNotification);
                    }
                });
    }
    private void showTrackingRequestNotification() {
        Snackbar snackbar = Snackbar.make(
                findViewById(android.R.id.content),
                "You have a tracking request.",
                Snackbar.LENGTH_INDEFINITE
        );

        // Configure to appear below status bar
        View view = snackbar.getView();
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) view.getLayoutParams();
        params.gravity = Gravity.TOP;

        // Add top margin to position below status bar
        int statusBarHeight = getStatusBarHeight();
        params.topMargin = statusBarHeight + dpToPx(8); // 8dp extra padding

        view.setLayoutParams(params);
        view.setBackgroundColor(ContextCompat.getColor(this, R.color.blue2));

        snackbar.setAction("View", v -> {
            showTrackingRequestDialog();
            snackbar.dismiss();
        });
        snackbar.show();
    }

    private int getStatusBarHeight() {
        int result = 0;
        int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            result = getResources().getDimensionPixelSize(resourceId);
        }
        return result;
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }


    private void listenForPendingTrackingRequests() {
        db.collection("trackingRequests")
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("status", "pending")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;

                    if (!snapshots.isEmpty()) {
                        runOnUiThread(this::showTrackingRequestNotification);
                    }
                });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("isSharing", isSharing);
        outState.putString("trackerEmail", currentTrackerEmail);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        isSharing = savedInstanceState.getBoolean("isSharing");
        currentTrackerEmail = savedInstanceState.getString("trackerEmail");
        updateSharingUI();
    }

    //main function of share location button
    //Real-time listener for friends' shared locations (blue markers)
    private void listenToSharedLocations() {
        if (sharedLocationListener != null) sharedLocationListener.remove();

        sharedLocationListener = db.collection("users")
                .document(currentUserId)
                .collection("sharedLocations")
                .addSnapshotListener((snapshots, e) -> {
                    // Skip if:
                    // - Tracking location (Tracker mode)
                    // - Forced sharing (Tracked User mode)
                    if (e != null || TrackLocation || isSharing) return;
                    if (snapshots == null || mMap == null) return;


                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        SharedLocation shared = dc.getDocument().toObject(SharedLocation.class);
                        if (shared == null) continue;

                        runOnUiThread(() -> {
                            try {
                                switch (dc.getType()) {
                                    case ADDED:
                                    case MODIFIED:
                                        if (shared.isSharing()) {
                                            if (!isSharing) { // Check if not tracking
                                                topStatusText.setText(shared.getEmail() + " has started sharing their location");
                                                topStatusText.setVisibility(View.VISIBLE);
                                                trackingStatusText.setText("Currently tracking: " + shared.getEmail());
                                                trackingStatusText.setVisibility(View.VISIBLE);
                                                bottomButtonLayout.setVisibility(View.GONE);
                                            }

                                            // Update map regardless of tracking state
                                            LatLng sharedLatLng = new LatLng(shared.getLatitude(), shared.getLongitude());
                                            mMap.clear();
                                            mMap.addMarker(new MarkerOptions()
                                                    .position(sharedLatLng)
                                                    .title(shared.getEmail())
                                                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)));
                                            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sharedLatLng, 15));
                                        } else {
                                            if (!isSharing) { // Check if not tracking
                                                topStatusText.setText(shared.getEmail() + " has stopped sharing their location");
                                                topStatusText.setVisibility(View.VISIBLE);
                                                trackingStatusText.setVisibility(View.GONE);
                                                bottomButtonLayout.setVisibility(View.VISIBLE);
                                            }
                                            mMap.clear();
                                        }
                                        break;
                                    case REMOVED:
                                        if (!isSharing) { // Check if not tracking
                                            topStatusText.setText("Sharing has been stopped");
                                            topStatusText.setVisibility(View.VISIBLE);
                                            trackingStatusText.setVisibility(View.GONE);
                                            bottomButtonLayout.setVisibility(View.VISIBLE);
                                        }
                                        mMap.clear();
                                        break;
                                }

                                // Auto-hide status messages after 5 seconds
                                new Handler().postDelayed(() -> {
                                    topStatusText.setVisibility(View.GONE);
                                }, 5000);

                            } catch (Exception ex) {
                                Log.e("UI Update", "Error updating UI", ex);
                            }
                        });
                    }
                });
    }

    //Listens for accepted tracking requests to start forced sharing
    //tracked user side
    private void listenForTrackingEnablement() {
        db.collection("trackingRequests")
                .whereEqualTo("receiverId", currentUserId)
                .whereEqualTo("status", "accepted")
                .addSnapshotListener((snapshots, e) -> {
                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.ADDED) {
                            TrackingRequest request = dc.getDocument().toObject(TrackingRequest.class);

                            if (isSharing) {
                                Log.d("Tracking", "Already sharing, ignoring new request");
                                return;
                            }

                            // Store tracker information
                            currentTrackerId = request.getRequesterId();
                            String trackerEmail = request.getRequesterEmail() != null ?
                                    request.getRequesterEmail() : "Unknown Tracker";
                            currentTrackerEmail = trackerEmail;

                            runOnUiThread(() -> {
                                isSharing = true;
                                updateSharingUI();
                                mMap.clear();
                            });

                            // Create sharedLocations document for the tracker
                            createSharedLocationForTracker(trackerEmail);
                            startTrackingSharing(request.getRequesterId());
                        }
                    }
                });
    }

    private void createSharedLocationForTracker(String trackerEmail) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                // Only create if we have actual location
                if (location != null) {
                    SharedLocation sharedLocation = new SharedLocation();
                    sharedLocation.setUserId(currentUserId);
                    sharedLocation.setEmail(auth.getCurrentUser().getEmail());
                    sharedLocation.setLatitude(location.getLatitude());
                    sharedLocation.setLongitude(location.getLongitude());
                    sharedLocation.setTimestamp(Timestamp.now());
                    sharedLocation.setSharing(true);

                    db.collection("users").document(currentTrackerId)
                            .collection("sharedLocations")
                            .document(currentUserId)
                            .set(sharedLocation);
                }
            });
        }
    }

    //Starts location updates when someone is tracking you
    @SuppressLint("MissingPermission")
    private void startTrackingSharing(String requesterId) {
        if (!shouldSendLocationUpdates || !isSharing) {
            Log.d("Tracking", "Sharing not enabled, aborting location updates");
            return;
        }

        // Use the unified location update system
        startLocationUpdates();

        // Get initial location
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    updateTrackerLocation(requesterId, location);
                }
            });
        }
    }

    //Sends your location to the tracker's Firestore collection
    private void updateTrackerLocation(String requesterId, Location location) {
        // First check if we should send updates
        if (!shouldSendLocationUpdates || !isSharing) return;

        String userEmail = auth.getCurrentUser() != null ?
                auth.getCurrentUser().getEmail() :
                "unknown@email.com";

        // Create both documents in a batch
        WriteBatch batch = db.batch();

        // 1. TrackingLocation document
        DocumentReference trackingRef = db.collection("users").document(requesterId)
                .collection("TrackingLocation")
                .document(currentUserId);

        TrackingLocation trackingLocation = new TrackingLocation();
        trackingLocation.setUserId(currentUserId);
        trackingLocation.setEmail(userEmail);
        trackingLocation.setLatitude(location.getLatitude());
        trackingLocation.setLongitude(location.getLongitude());
        trackingLocation.setActive(true);

        batch.set(trackingRef, trackingLocation);

        // 2. SharedLocation document
        DocumentReference sharedRef = db.collection("users").document(requesterId)
                .collection("sharedLocations")
                .document(currentUserId);

        SharedLocation sharedLocation = new SharedLocation();
        sharedLocation.setUserId(currentUserId);
        sharedLocation.setEmail(userEmail);
        sharedLocation.setLatitude(location.getLatitude());
        sharedLocation.setLongitude(location.getLongitude());
        sharedLocation.setTimestamp(Timestamp.now());
        sharedLocation.setSharing(true);

        batch.set(sharedRef, sharedLocation);

        // Commit both updates atomically
        batch.commit().addOnFailureListener(e ->
                Log.e("Tracking", "Batch update failed", e));
    }

    //Real-time updates for tracked friends' locations (red markers)
    private void listenToTrackLocations() {
        if (trackingListener != null) trackingListener.remove();

        trackingListener = db.collection("users")
                .document(currentUserId)
                .collection("TrackingLocation")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e("TrackLocation", "Listen failed", e);
                        return;
                    }

                    if (snapshots == null || mMap == null) return;

                    boolean activeTrackingExists = false;
                    boolean currentTrackedUserInactive = false;

                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        TrackingLocation trackLocation = dc.getDocument().toObject(TrackingLocation.class);
                        String docId = dc.getDocument().getId();

                        // Only process the currently tracked user
                        if (!docId.equals(currentTrackingId)) continue;

                        switch (dc.getType()) {
                            case ADDED:
                            case MODIFIED:
                                if (trackLocation.isActive()) {
                                    activeTrackingExists = true;
                                    runOnUiThread(() -> {
                                        TrackLocation = true;
                                        trackingStatusText.setText("Currently tracking: " + trackLocation.getEmail());
                                        trackingStatusText.setVisibility(View.VISIBLE);
                                        updateTrackerMap(trackLocation);
                                    });
                                } else {
                                    // CHANGE: Handle inactive state immediately
                                    runOnUiThread(() -> resetTrackerUI());
                                }
                                break;
                            case REMOVED: // NEW: Handle document deletion
                                runOnUiThread(() -> resetTrackerUI());
                                break;
                        }
                    }

                    // Handle inactive or removed tracking
                    if (currentTrackedUserInactive || !activeTrackingExists) {
                        runOnUiThread(() -> resetTrackingState(currentTrackingId));
                    }
                });
    }

    private void updateTrackerMap(TrackingLocation trackLocation) {
        try {
            mMap.clear(); // Remove all existing markers
            LatLng trackLatLng = new LatLng(
                    trackLocation.getLatitude(),
                    trackLocation.getLongitude()
            );

            String markerTitle = trackLocation.getEmail() != null ?
                    trackLocation.getEmail() : "Tracked User";

            mMap.addMarker(new MarkerOptions()
                    .position(trackLatLng)
                    .title(markerTitle)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(trackLatLng, 15));
        } catch (Exception e) {
            Log.e("MapUpdate", "Error updating tracker map", e);
        }
    }

    //function of track members button
    //tracker side
    private void listenForAcceptedRequests() {
        db.collection("trackingRequests")
                .whereEqualTo("requesterId", currentUserId)
                .whereEqualTo("status", "accepted")
                .addSnapshotListener((snapshots, e) -> {
                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.ADDED) {
                            TrackingRequest request = dc.getDocument().toObject(TrackingRequest.class);

                            runOnUiThread(() -> {
                                String trackedEmail = request.getReceiverEmail() != null ?
                                        request.getReceiverEmail() : "Unknown User";
                                // Update tracking UI
                                topStatusText.setText(trackedEmail + " accepted your request");
                                trackingStatusText.setText("Currently tracking: " + trackedEmail);
                                topStatusText.setVisibility(View.VISIBLE);
                                trackingStatusText.setVisibility(View.VISIBLE);
                            });

                            startTrackingUser(request.getReceiverId(), request.getReceiverEmail());
                            dc.getDocument().getReference().delete();
                        }
                    }
                });
    }

    //used by oncreate
    private void showTrackingRequestDialog() {
        Intent intent = new Intent(this, TrackingRequestActivity.class);
        startActivity(intent);
    }

    //used by oncreate, show confirmation bfr delete for dialog
    private void toggleSharingState() {
        if (isSharing) {
            new AlertDialog.Builder(this)
                    .setTitle("Stop Sharing")
                    .setMessage("Stop sharing location with " + currentTrackerEmail + "?")
                    .setPositiveButton("Yes", (d, w) -> stopSharing())
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            showShareDialog();
        }
    }

    //used by oncreate, loads user's friend list from firebase
    private void loadMyCircleFriends() {
        db.collection("users").document(currentUserId).collection("friends")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    myCircleFriends.clear();
                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            Friend friend = doc.toObject(Friend.class);
                            if (friend != null && friend.getEmail() != null) {
                                myCircleFriends.add(friend);
                            } else {
                                Log.w("FriendLoad", "Invalid friend document: " + doc.getId());
                            }
                        }
                    } else {
                        Log.d("FriendLoad", "No friends found in My Circle");
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load My Circle", Toast.LENGTH_SHORT).show();
                    Log.e("Firestore", "Error loading friends", e);
                });
    }

    //used by onCreate, check or request location permissions
    //Handles map/location permissions
    private void enableUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null && !TrackLocation) { // Only show when not tracking
                LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15));
                mMap.addMarker(new MarkerOptions()
                        .position(currentLatLng)
                        .title("You are here"));
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {

        if (menuItem.getItemId() == R.id.nav_home) {
            Toast.makeText(this, "You are already on the Home page", Toast.LENGTH_SHORT).show();
        } else if (menuItem.getItemId() == R.id.nav_about) {
            Intent aboutIntent = new Intent(this, aboutActivity.class);
            startActivity(aboutIntent);
        } else if (menuItem.getItemId() == R.id.nav_profile) {
            Intent homeIntent = new Intent(this, profileActivity.class);
            startActivity(homeIntent);
        } else if (menuItem.getItemId() == R.id.nav_mycircle) {
            Intent homeIntent = new Intent(this, myCircleActivity.class);
            startActivity(homeIntent);
        } else if (menuItem.getItemId() == R.id.nav_friend) {
            Intent homeIntent = new Intent(this, FriendRequestActivity.class);
            startActivity(homeIntent);
        } else if (menuItem.getItemId() == R.id.nav_logout) {
            // Handle Logout
            auth.signOut(); // Sign out from Firebase
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

            // Redirect to Login Activity
            Intent loginIntent = new Intent(this, loginActivity.class);
            loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clear activity stack
            startActivity(loginIntent);
            finish(); // Close homeActivity
        }

        drawerLayout.closeDrawer(START); // Close drawer after item selection
        return true;
    }

    //SHARE LOCATION BUTTON
    //1. display dialog for sharing
    private void showShareDialog() {
        if (myCircleFriends.isEmpty()) {
            Toast.makeText(this, "No friends in My Circle to share with.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] friendEmails = new String[myCircleFriends.size()];
        boolean[] selected = new boolean[myCircleFriends.size()];

        for (int i = 0; i < myCircleFriends.size(); i++) {
            friendEmails[i] = myCircleFriends.get(i).getEmail();
            selected[i] = false;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Share with My Circle");

        builder.setMultiChoiceItems(friendEmails, selected, (dialog, which, isChecked) -> {
            selected[which] = isChecked;
        });

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            List<String> selectedFriends = new ArrayList<>();
            for (int i = 0; i < selected.length; i++) {
                if (selected[i]) {
                    selectedFriends.add(myCircleFriends.get(i).getUserId());
                }
            }

            if (!selectedFriends.isEmpty()) {
                startSharingWithFriends(selectedFriends);
            } else {
                Toast.makeText(this, "Please select at least one friend.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }

    //2. Creates sharing documents in Firestore for selected friends
    //Initiates location sharing with selected friends
    private void startSharingWithFriends(List<String> friendIds) {
        // Clear previous state
        if (isSharing) stopSharing();

        currentTrackerEmail = friendIds.size() == 1 ?
                getFriendById(friendIds.get(0)).getEmail() :
                friendIds.size() + " friends";

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    for (String friendId : friendIds) {
                        Friend friend = getFriendById(friendId);
                        if (friend != null) {
                            updateFriendSharedLocation(friend, location);
                        }
                    }

                    // Start unified location updates
                    startLocationUpdates();
                    isSharing = true;
                    updateSharingUI();
                }
            });
        }
    }

    //Writes shared location to friends' Firestore
    private void updateFriendSharedLocation(Friend friend, Location location) {
        SharedLocation sharedLocation = new SharedLocation();
        sharedLocation.setUserId(currentUserId);
        sharedLocation.setEmail(auth.getCurrentUser().getEmail());
        sharedLocation.setLatitude(location.getLatitude());
        sharedLocation.setLongitude(location.getLongitude());
        sharedLocation.setTimestamp(Timestamp.now());
        sharedLocation.setSharing(true);

        db.collection("users").document(friend.getUserId())
                .collection("sharedLocations")
                .document(currentUserId)
                .set(sharedLocation);
    }

    //configures location request parameters
    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Stop any existing updates
        stopLocationUpdates();

        // Create unified callback
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;

                Location location = locationResult.getLastLocation();
                if (location == null) return;

                // Handle all location update types in one place
                if (isSharing) {
                    // Forced sharing (tracking enablement)
                    if (currentTrackerId != null) {
                        updateTrackerLocation(currentTrackerId, location);
                    }

                    // Voluntary sharing
                    updateSharedLocations(location);
                }
            }
        };

        // Start updates
        fusedLocationClient.requestLocationUpdates(locationRequest,
                locationCallback,
                Looper.getMainLooper());

        isLocationUpdatesActive = true;
    }

    //find friend by ID, used when processing sharing or tracking sessions
    private Friend getFriendById(String friendId) {
        for (Friend friend : myCircleFriends) {
            if (friend.getUserId().equals(friendId)) {
                return friend;
            }
        }
        return null;
    }

    // 3. for share button function: updates firestore with current location data
    private void updateSharedLocations(Location location) {

        if (!shouldSendLocationUpdates) return;
        if (location == null || !isSharing) return;

        SharedLocation sharedLocation = new SharedLocation();
        sharedLocation.setUserId(currentUserId);
        sharedLocation.setEmail(auth.getCurrentUser() != null ? auth.getCurrentUser().getEmail() : "");
        sharedLocation.setLatitude(location.getLatitude());
        sharedLocation.setLongitude(location.getLongitude());
        sharedLocation.setTimestamp(Timestamp.now());
        sharedLocation.setSharing(true);

        // Only update friends we're currently sharing with
        for (String friendId : getCurrentlySharingWithFriendIds()) {
            db.collection("users").document(friendId)
                    .collection("sharedLocations")
                    .document(currentUserId)
                    .set(sharedLocation)
                    .addOnFailureListener(e -> {
                        Log.e("Firestore", "Failed to update shared location", e);
                    });
        }
    }

    private List<String> getCurrentlySharingWithFriendIds() {
        List<String> friendIds = new ArrayList<>();
        if (currentTrackerEmail != null) {
            if (currentTrackerEmail.contains("friends")) {
                // If sharing with multiple friends, return all friend IDs
                for (Friend friend : myCircleFriends) {
                    friendIds.add(friend.getUserId());
                }
            } else {
                // If sharing with one friend, find their ID
                for (Friend friend : myCircleFriends) {
                    if (friend.getEmail().equals(currentTrackerEmail)) {
                        friendIds.add(friend.getUserId());
                        break;
                    }
                }
            }
        }
        return friendIds;
    }

    //4. stop sharing
    private void stopSharing() {
        // Immediately stop all location updates
        shouldSendLocationUpdates = false;
        isSharing = false;
        stopLocationUpdates();

        // Create a batch to update all documents atomically
        WriteBatch batch = db.batch();

        // 1. Update TrackingLocation to inactive
        if (currentTrackerId != null) {
            DocumentReference trackingRef = db.collection("users").document(currentTrackerId)
                    .collection("TrackingLocation")
                    .document(currentUserId);

            Map<String, Object> trackingUpdates = new HashMap<>();
            trackingUpdates.put("active", false);
            batch.update(trackingRef, trackingUpdates);

            // 2. Update sharedLocations to sharing=false
            DocumentReference sharedRef = db.collection("users").document(currentTrackerId)
                    .collection("sharedLocations")
                    .document(currentUserId);

            Map<String, Object> sharedUpdates = new HashMap<>();
            sharedUpdates.put("sharing", false);
            sharedUpdates.put("timestamp", Timestamp.now());
            batch.set(sharedRef, sharedUpdates, SetOptions.merge());
        }

        // Update voluntary sharing friends
        for (String friendId : getCurrentlySharingWithFriendIds()) {
            DocumentReference friendRef = db.collection("users").document(friendId)
                    .collection("sharedLocations")
                    .document(currentUserId);

            Map<String, Object> friendUpdates = new HashMap<>();
            friendUpdates.put("sharing", false);
            friendUpdates.put("timestamp", Timestamp.now());
            batch.set(friendRef, friendUpdates, SetOptions.merge());
        }

        // Execute batch synchronously
        new Thread(() -> {
            try {
                Tasks.await(batch.commit());
                Log.d("StopSharing", "Batch commit successful");

                runOnUiThread(() -> {
                    currentTrackerEmail = null;
                    currentTrackerId = null;
                    updateSharingUI();
                    Toast.makeText(homeActivity.this,
                            "Stopped sharing location", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.e("StopSharing", "Batch commit failed", e);
                runOnUiThread(() -> Toast.makeText(homeActivity.this,
                        "Error stopping sharing", Toast.LENGTH_SHORT).show());
            }

            // Additional cleanup after batch commit
            runOnUiThread(() -> {
                // Clear any residual state
                mMap.clear();

                // Restore user's location
                enableUserLocation();
            });
        }).start();
    }

    private void resetTrackerUI() {
        runOnUiThread(() -> {
            mMap.clear();
            TrackLocation = false;
            currentTrackingEmail = null;
            currentTrackingId = null;

            // Reset UI elements
            topStatusText.setText("Tracking stopped");
            topStatusText.setVisibility(View.VISIBLE);
            trackingStatusText.setVisibility(View.GONE);
            shareButton.setVisibility(View.VISIBLE);
            trackButton.setText("Track Members");
            bottomButtonLayout.setVisibility(View.VISIBLE);

            // Auto-hide status after 3 seconds
            new Handler().postDelayed(() -> {
                topStatusText.setVisibility(View.GONE);
            }, 3000);

            // Remove tracking listener
            if (trackingListener != null) {
                trackingListener.remove();
                trackingListener = null;
            }
        });
    }

    private String getFriendIdFromEmail(String email) {
        for (Friend friend : myCircleFriends) {
            if (friend.getEmail().equals(email)) {
                return friend.getUserId();
            }
        }
        return null;
    }

    //used by onCreate, startsharingwithfriends, stopsharing
    // update share button text, shows or hides statues texts
    //Toggles UI between sharing/tracking states
    private void updateSharingUI() {
        runOnUiThread(() -> {
            if (isSharing) {
                // Always show tracker email in status
                String statusMessage = "Enable location sharing with: " +
                        (currentTrackerEmail != null ? currentTrackerEmail : "Tracker");
                topStatusText.setText(statusMessage);
                topStatusText.setVisibility(View.VISIBLE);

                // Make sure "Stop Sharing" button is visible
                shareButton.setText("Stop Sharing");
                shareButton.setVisibility(View.VISIBLE);
                trackButton.setVisibility(View.GONE);
                trackingStatusText.setVisibility(View.GONE);

                // Ensure bottom layout is visible
                bottomButtonLayout.setVisibility(View.VISIBLE);
            } else {
                // Default state
                shareButton.setText("Share Location");
                trackButton.setVisibility(View.VISIBLE);
                topStatusText.setVisibility(View.GONE);
                trackingStatusText.setVisibility(View.GONE);
                bottomButtonLayout.setVisibility(View.VISIBLE);
            }
        });
    }


    //used by stopsharing(), removes location update callbacks
    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            locationCallback = null;
            isLocationUpdatesActive = false;
            Log.d("LocationUpdates", "Location updates stopped");
        }
    }

    //used by stopsharing()
    //create notification document in firebase. informs friends when sharing stops
    private void sendSharingStoppedNotification(String friendId) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("type", "sharing_stopped");
        notification.put("message", auth.getCurrentUser().getEmail() + " has stopped sharing their location");
        notification.put("timestamp", System.currentTimeMillis());
        notification.put("read", false);

        db.collection("users").document(friendId)
                .collection("notifications")
                .add(notification)
                .addOnFailureListener(e -> {
                    Log.e("Notification", "Failed to send sharing stopped notification", e);
                });
    }

    //TRACK MEMBERS BUTTON
    //1. show dialog to select friends to track
    private void showTrackDialog() {
        if (myCircleFriends.isEmpty()) {
            Toast.makeText(this, "No friends in My Circle to track.", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] friendEmails = new String[myCircleFriends.size()];
        boolean[] selected = new boolean[myCircleFriends.size()];

        for (int i = 0; i < myCircleFriends.size(); i++) {
            friendEmails[i] = myCircleFriends.get(i).getEmail();
            selected[i] = false;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Request Tracking:");

        builder.setMultiChoiceItems(friendEmails, selected, (dialog, which, isChecked) -> {
            selected[which] = isChecked;
        });

        builder.setPositiveButton("Send Request", (dialog, which) -> {
            for (int i = 0; i < selected.length; i++) {
                if (selected[i]) {
                    Friend selectedFriend = myCircleFriends.get(i);
                    sendTrackingRequest(selectedFriend);
                }
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.create().show();
    }

    //called by showTrackDialog(), create tracking request document
    private void sendTrackingRequest(Friend friend) {
        // Get current user's email
        String currentUserEmail = auth.getCurrentUser().getEmail();

        // Create a new tracking request with all required fields
        TrackingRequest request = new TrackingRequest();
        request.setRequesterId(currentUserId);
        request.setRequesterEmail(auth.getCurrentUser().getEmail()); // MUST set
        request.setReceiverId(friend.getUserId());
        request.setReceiverEmail(friend.getEmail()); // MUST set
        request.setStatus("pending");

        // Add to Firestore
        db.collection("trackingRequests")
                .add(request)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Tracking request sent to " + friend.getEmail(), Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to send request to " + friend.getEmail(), Toast.LENGTH_SHORT).show();
                });
    }

    //2. initializes tracking session
    //Begins tracking session after request acceptance
    private void startTrackingUser(String targetId, String targetEmail) {
        currentTrackingId = targetId;
        currentTrackingEmail = targetEmail;
        TrackLocation = true;

        // UI setup
        trackButton.setText("Stop Tracking");
        shareButton.setVisibility(View.GONE);
        bottomButtonLayout.setVisibility(View.GONE);
        trackingStatusText.setVisibility(View.VISIBLE);

        // Remove previous listener
        if (trackingListener != null) {
            trackingListener.remove();
        }

        // Listen to specific document
        trackingListener = db.collection("users").document(currentUserId)
                .collection("TrackingLocation")
                .document(targetId)
                .addSnapshotListener((snapshot, e) -> {
                    if (e != null) return;

                    // Handle document deletion
                    if (snapshot == null || !snapshot.exists()) {
                        resetTrackingState(targetId);
                        return;
                    }

                    TrackingLocation loc = snapshot.toObject(TrackingLocation.class);
                    if (loc == null) {
                        resetTrackingState(targetId);
                        return;
                    }

                    // Handle sharing stopped case
                    if (!loc.isActive()) {
                        resetTrackingState(targetId);
                        return;
                    }

                    // Update UI only if actively tracking
                    if (TrackLocation) {
                        runOnUiThread(() -> {
                            trackingStatusText.setText("Currently tracking: " + loc.getEmail());
                            updateTrackerMap(loc);
                        });
                    }
                });
    }

    //3. stop tracking
    private void stopTracking() {
        new AlertDialog.Builder(this)
                .setTitle("Stop Tracking")
                .setMessage("Stop tracking " + currentTrackingEmail + "?")
                .setPositiveButton("Yes", (d, w) -> {
                    if (trackingListener != null) {
                        trackingListener.remove();
                    }
                    resetTrackingState(currentTrackingId);
                    // Clear tracker UI elements
                    topStatusText.setVisibility(View.GONE);
                    trackingStatusText.setVisibility(View.GONE);
                    bottomButtonLayout.setVisibility(View.VISIBLE);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    //called by stopTracking()
    private void resetTrackingState(String targetId) {
        runOnUiThread(() -> {
            if (TrackLocation) {
                TrackLocation = false;
                mMap.clear();

                // Immediately reset UI elements
                topStatusText.setVisibility(View.GONE);
                trackingStatusText.setVisibility(View.GONE);
                shareButton.setVisibility(View.VISIBLE);
                trackButton.setText("Track Members");
                bottomButtonLayout.setVisibility(View.VISIBLE);

                // Remove listener
                if (trackingListener != null) {
                    trackingListener.remove();
                    trackingListener = null;
                }

                // Clear Firestore document
                if (targetId != null) {
                    db.collection("users").document(currentUserId)
                            .collection("TrackingLocation")
                            .document(targetId)
                            .delete();
                }

                // Restore user's location display
                enableUserLocation();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (sharedLocationListener != null) {
            sharedLocationListener.remove();
        }
        if (trackingListener != null) {
            trackingListener.remove();
        }
        stopLocationUpdates();
    }

}
