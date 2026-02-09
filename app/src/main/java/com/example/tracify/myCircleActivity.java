package com.example.tracify;

import static androidx.core.view.GravityCompat.START;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tracify.adapter.FriendAdapter;
import com.example.tracify.model.Friend;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class myCircleActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private RecyclerView friendsRecyclerView;
    private FriendAdapter adapter;
    private List<Friend> friendList = new ArrayList<>();
    private TextView requestSentText;
    private FirebaseFirestore db;
    private String currentUserId;
    private DrawerLayout drawerLayout;
    private FirebaseAuth auth;
    private LinearLayout searchLayout;
    private EditText emailSearchEditText;
    private ImageButton clearSearchButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mycircle);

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
        friendsRecyclerView = findViewById(R.id.friendsRecyclerView);
        requestSentText = findViewById(R.id.requestSentText);
        searchLayout = findViewById(R.id.searchLayout);
        emailSearchEditText = findViewById(R.id.emailSearchEditText);
        clearSearchButton = findViewById(R.id.clearSearchButton);

        // Set up add friend button
        findViewById(R.id.addFriendButton).setOnClickListener(v -> {
            searchLayout.setVisibility(View.VISIBLE);
            emailSearchEditText.requestFocus();
        });

        // Set up clear search button
        clearSearchButton.setOnClickListener(v -> {
            emailSearchEditText.setText("");
            searchLayout.setVisibility(View.GONE);
        });

        // Set up search text watcher
        emailSearchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    searchUserByEmail(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        setupRecyclerView();
        loadFriends();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {
        if (menuItem.getItemId() == R.id.nav_mycircle) {
            Toast.makeText(this, "You are already on My Circle page", Toast.LENGTH_SHORT).show();
        } else if (menuItem.getItemId() == R.id.nav_home) {
            Intent homeIntent = new Intent(this, homeActivity.class);
            startActivity(homeIntent);
        } else if (menuItem.getItemId() == R.id.nav_profile) {
            Intent profileIntent = new Intent(this, profileActivity.class);
            startActivity(profileIntent);
        } else if (menuItem.getItemId() == R.id.nav_about) {
            Intent aboutIntent = new Intent(this, aboutActivity.class);
            startActivity(aboutIntent);
        } else if (menuItem.getItemId() == R.id.nav_friend) {
            Intent friendIntent = new Intent(this, FriendRequestActivity.class);
            startActivity(friendIntent);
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

    // Rest of your existing methods remain unchanged...
    private void setupRecyclerView() {
        adapter = new FriendAdapter(friendList, new FriendAdapter.OnFriendActionListener() {
            @Override
            public void onRequestClick(Friend friend) {
                sendFriendRequest(friend.getEmail());
            }
        });

        friendsRecyclerView.setHasFixedSize(true);
        friendsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        friendsRecyclerView.setAdapter(adapter);
        friendsRecyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
    }

    private void loadFriends() {
        db.collection("users").document(currentUserId).collection("friends")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        friendList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Friend friend = document.toObject(Friend.class);
                            friendList.add(friend);
                        }
                        adapter.notifyDataSetChanged();
                        Log.d("MyCircle", "Loaded " + friendList.size() + " friends");
                    } else {
                        Log.e("MyCircle", "Error loading friends", task.getException());
                    }
                });
    }

    private void showAddFriendDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Friend");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setHint("Enter friend's email");
        builder.setView(input);

        builder.setPositiveButton("Search", (dialog, which) -> {
            String email = input.getText().toString().trim();
            searchUserByEmail(email);
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void searchUserByEmail(String email) {
        db.collection("users")
                .whereEqualTo("email", email)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                        String userId = document.getId();
                        Friend friend = new Friend(userId, email, "pending");
                        friendList.add(friend);
                        adapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void sendFriendRequest(String friendEmail) {
        Map<String, Object> request = new HashMap<>();
        request.put("senderId", currentUserId);
        request.put("senderEmail", auth.getCurrentUser().getEmail());
        request.put("receiverEmail", friendEmail);
        request.put("status", "pending");
        request.put("timestamp", FieldValue.serverTimestamp());

        db.collection("friendRequests").add(request)
                .addOnSuccessListener(documentReference -> {
                    requestSentText.setVisibility(View.VISIBLE);
                    new Handler().postDelayed(() -> requestSentText.setVisibility(View.GONE), 2000);
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to send request", Toast.LENGTH_SHORT).show());
    }
}