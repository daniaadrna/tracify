package com.example.tracify;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.example.tracify.utils.FirebaseUtil;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class StarterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth; // Firebase Authentication Instance

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_starter);

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    FirebaseUser currentUser = mAuth.getCurrentUser();
                    if (currentUser != null) {
                        // User is logged in, go to Home
                        startActivity(new Intent(StarterActivity.this, homeActivity.class));
                    } else {
                        // User is not logged in, go to Login
                        startActivity(new Intent(StarterActivity.this, loginActivity.class));
                    }
                } catch (Exception e) {
                    Log.e("StarterActivity", "Error checking login status", e);
                    startActivity(new Intent(StarterActivity.this, loginActivity.class));
                }
                finish();
            }
        }, 1000);
    }
}
