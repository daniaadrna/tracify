package com.example.tracify;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.tracify.model.UserModel;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class signupActivity extends AppCompatActivity {

    EditText signupName, signupEmail, signupUsername, signupPassword;
    TextView loginRedirectText;
    Button signupButton;
    FirebaseAuth mAuth;
    FirebaseDatabase database;
    DatabaseReference reference;
    FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize UI components
        signupName = findViewById(R.id.signup_name);
        signupEmail = findViewById(R.id.signup_email);
        signupUsername = findViewById(R.id.signup_username);
        signupPassword = findViewById(R.id.signup_password);
        signupButton = findViewById(R.id.signup_button);
        loginRedirectText = findViewById(R.id.loginRedirectText);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();
        firestore = FirebaseFirestore.getInstance();

        signupButton.setOnClickListener(view -> {

            // Get user input
            String name = signupName.getText().toString().trim();
            String email = signupEmail.getText().toString().trim();
            String username = signupUsername.getText().toString().trim();
            String password = signupPassword.getText().toString().trim();

            // Validate inputs
            if (TextUtils.isEmpty(name)) {
                signupName.setError("Name is required");
                signupName.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(email)) {
                signupEmail.setError("Email is required");
                signupEmail.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(username)) {
                signupUsername.setError("Username is required");
                signupUsername.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(password)) {
                signupPassword.setError("Password is required");
                signupPassword.requestFocus();
                return;
            }

            // Create user with Firebase Authentication
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();

                                // Create a user object
                                UserModel userModel = new UserModel(email, username, password, Timestamp.now());

                                // Save to Realtime Database
                                reference = database.getReference("users").child(userId);
                                reference.setValue(userModel).addOnCompleteListener(task1 -> {
                                    if (task1.isSuccessful()) {
                                        // Save to Firestore
                                        saveToFirestore(userId, userModel);
                                    } else {
                                        Toast.makeText(signupActivity.this, "Failed to store user data in Realtime Database.", Toast.LENGTH_SHORT).show();
                                    }
                                }).addOnFailureListener(e -> {
                                    Toast.makeText(signupActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                            }
                        } else {
                            Toast.makeText(signupActivity.this, "Signup failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        // Redirect to LoginActivity on click
        loginRedirectText.setOnClickListener(view -> {
            Intent intent = new Intent(signupActivity.this, loginActivity.class);
            startActivity(intent);
        });
    }

    // Save user data to Firestore
    private void saveToFirestore(String userId, UserModel user) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("email", user.getEmail());
        userData.put("username", user.getUsername());
        userData.put("password", user.getPassword());
        userData.put("createdTimestamp", user.getCreatedTimestamp());

        firestore.collection("users").document(userId).set(userData)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(signupActivity.this, "Signup successful!", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(signupActivity.this, loginActivity.class));
                        finish();
                    } else {
                        Toast.makeText(signupActivity.this, "Failed to store user data in Firestore.", Toast.LENGTH_SHORT).show();
                    }
                }).addOnFailureListener(e -> {
                    Toast.makeText(signupActivity.this, "Firestore Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
