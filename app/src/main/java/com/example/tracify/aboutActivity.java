package com.example.tracify;

import static androidx.core.view.GravityCompat.START;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class aboutActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private FirebaseAuth auth; // Firebase Authentication instance

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // Initialize DrawerLayout
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.navigation_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Initialize Firebase Authentication
        auth = FirebaseAuth.getInstance();

        // Menu Button
        findViewById(R.id.menu_button).setOnClickListener(v -> {
            if (drawerLayout.isDrawerOpen(findViewById(R.id.navigation_view))) {
                drawerLayout.closeDrawer(findViewById(R.id.navigation_view));
            } else {
                drawerLayout.openDrawer(findViewById(R.id.navigation_view));
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem menuItem) {

        if (menuItem.getItemId() == R.id.nav_about) {
            Toast.makeText(this, "You are already on the About page", Toast.LENGTH_SHORT).show();
        } else if (menuItem.getItemId() == R.id.nav_home) {
            Intent homeIntent = new Intent(this, homeActivity.class);
            startActivity(homeIntent);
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
            finish(); // Close aboutActivity
        }

        drawerLayout.closeDrawer(START); // Close drawer after item selection
        return true;
    }

    @Override
    public void onPointerCaptureChanged(boolean hasCapture) {
        super.onPointerCaptureChanged(hasCapture);
    }
}
