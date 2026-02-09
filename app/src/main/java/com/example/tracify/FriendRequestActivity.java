package com.example.tracify;

import static androidx.core.view.GravityCompat.START;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tracify.adapter.RequestAdapter;
import com.example.tracify.model.Friend;
import com.example.tracify.model.FriendRequest;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FriendRequestActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private RecyclerView requestsRecyclerView;
    private RequestAdapter adapter;
    private List<FriendRequest> requestList = new ArrayList<>();
    private FirebaseFirestore db;
    private String currentUserId;
    private DrawerLayout drawerLayout;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_friend_request);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUserId = auth.getCurrentUser().getUid();

        // Initialize Drawer Navigation
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.navigation_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Set up menu button
        findViewById(R.id.menu_button).setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(START)) {
                drawerLayout.closeDrawer(START);
            } else {
                drawerLayout.openDrawer(START);
            }
        });

        // Initialize UI components
        requestsRecyclerView = findViewById(R.id.requestsRecyclerView);
        setupRecyclerView();
        loadFriendRequests();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.nav_friend) {
            Toast.makeText(this, "You are already on Friend Requests page", Toast.LENGTH_SHORT).show();
        } else if (menuItem.getItemId() == R.id.nav_home) {
            Intent homeIntent = new Intent(this, homeActivity.class);
            startActivity(homeIntent);
        } else if (menuItem.getItemId() == R.id.nav_profile) {
            Intent profileIntent = new Intent(this, profileActivity.class);
            startActivity(profileIntent);
        } else if (menuItem.getItemId() == R.id.nav_about) {
            Intent aboutIntent = new Intent(this, aboutActivity.class);
            startActivity(aboutIntent);
        } else if (menuItem.getItemId() == R.id.nav_mycircle) {
            Intent myCircleIntent = new Intent(this, myCircleActivity.class);
            startActivity(myCircleIntent);
        } else if (menuItem.getItemId() == R.id.nav_logout) {
            auth.signOut();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            Intent loginIntent = new Intent(this, loginActivity.class);
            loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(loginIntent);
            finish();
        }

        drawerLayout.closeDrawer(START);
        return true;
    }

    private void setupRecyclerView() {
        adapter = new RequestAdapter(requestList, new RequestAdapter.OnRequestActionListener() {
            @Override
            public void onAccept(FriendRequest request) {
                acceptFriendRequest(request);
            }

            @Override
            public void onDecline(FriendRequest request) {
                declineFriendRequest(request);
            }
        });

        requestsRecyclerView.setHasFixedSize(true);
        requestsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        requestsRecyclerView.setAdapter(adapter);
        requestsRecyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
    }

    private void loadFriendRequests() {
        db.collection("friendRequests")
                .whereEqualTo("receiverEmail", auth.getCurrentUser().getEmail())
                .whereEqualTo("status", "pending")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        requestList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            FriendRequest request = document.toObject(FriendRequest.class);
                            request.setRequestId(document.getId());
                            requestList.add(request);
                            Log.d("FriendRequest", "Found request from: " + request.getSenderEmail());
                        }
                        adapter.notifyDataSetChanged();
                        Log.d("FriendRequest", "Total requests: " + requestList.size());
                    } else {
                        Log.e("FriendRequest", "Error loading requests", task.getException());
                    }
                });
    }

    private void acceptFriendRequest(FriendRequest request) {
        //ensure have valid data
        if (request == null || request.getSenderId() == null || request.getSenderEmail() == null) {
            Toast.makeText(this, "Invalid friend request", Toast.LENGTH_SHORT).show();
            return;
        }

        //create friend objects with non-null values
        Friend friend1 = new Friend(request.getSenderId(), request.getSenderEmail(), "friend");
        Friend friend2 = new Friend(currentUserId, auth.getCurrentUser().getEmail(), "friend");

        WriteBatch batch = db.batch();

        //add to current user's friends
        batch.set(db.collection("users").document(currentUserId)
                .collection("friends").document(request.getSenderId()), friend1);

        //add to sender's friends
        batch.set(db.collection("users").document(request.getSenderId())
                .collection("friends").document(currentUserId), friend2);

        //update request status
        batch.update(db.collection("friendRequests").document(request.getRequestId()),
                "status", "accepted");

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    requestList.remove(request);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Friend added", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(this, myCircleActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to accept request", Toast.LENGTH_SHORT).show();
                    Log.e("FriendRequest", "Error accepting request", e);
                });
    }

    private void declineFriendRequest(FriendRequest request) {
        db.collection("friendRequests").document(request.getRequestId())
                .update("status", "declined")
                .addOnSuccessListener(aVoid -> {
                    requestList.remove(request);
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Request declined", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to decline request", Toast.LENGTH_SHORT).show());
    }
}