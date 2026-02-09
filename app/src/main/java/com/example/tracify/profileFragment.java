package com.example.tracify;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.NonNull;

import androidx.fragment.app.Fragment;

import com.example.tracify.model.UserModel;
import com.example.tracify.utils.AndroidUtil;
import com.example.tracify.utils.FirebaseUtil;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import android.net.Uri;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityCompat;



public class profileFragment extends Fragment {

    ImageView profilePic, usernameEditIcon, passwordEditIcon, passwordEyeIcon;
    EditText emailInput, usernameInput, passwordInput, currentPasswordInput;
    Button deleteAccountBtn;
    ProgressBar progressBar;
    UserModel currentUserModel;
    FirebaseAuth auth;

    private static final int STORAGE_PERMISSION_CODE = 100;
    private StorageReference storageReference;
    private ActivityResultLauncher<String> imagePickerLauncher;
    private Uri selectedImageUri;


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // Initialize Views
        profilePic = view.findViewById(R.id.changeImg);
        emailInput = view.findViewById(R.id.profile_email);
        usernameInput = view.findViewById(R.id.profile_username);
        passwordInput = view.findViewById(R.id.profile_password);
        progressBar = view.findViewById(R.id.profile_progress_bar);
        usernameEditIcon = view.findViewById(R.id.username_edit_icon);
        passwordEditIcon = view.findViewById(R.id.password_edit_icon);
        passwordEyeIcon = view.findViewById(R.id.password_eye_icon);
        currentPasswordInput = view.findViewById(R.id.current_password_input);
        deleteAccountBtn = view.findViewById(R.id.delete_account_button);
        auth = FirebaseAuth.getInstance();
        currentPasswordInput.setVisibility(View.GONE);

        storageReference = FirebaseStorage.getInstance().getReference("profile_pics");

        setInProgress(true);
        getUserData();


        // Initialize the image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        uploadImageToFirebase();
                    }
                }
        );

        // Set click listener for profile picture
        profilePic.setOnClickListener(v -> checkPermissionAndOpenImagePicker());

        emailInput.setOnClickListener(v -> Toast.makeText(getContext(), "Email cannot be changed", Toast.LENGTH_SHORT).show());

        usernameEditIcon.setOnClickListener(v -> {
            if (!usernameInput.isEnabled()) {
                usernameInput.setEnabled(true);
                usernameInput.requestFocus();
                usernameInput.setSelection(usernameInput.getText().length());
                usernameEditIcon.setImageResource(R.drawable.baseline_done_24);
            } else {
                String newUsername = usernameInput.getText().toString().trim();
                if (newUsername.isEmpty()) {
                    usernameInput.setError("Username cannot be empty");
                    return;
                }

                new AlertDialog.Builder(getContext())
                        .setTitle("Update Username?")
                        .setMessage("Are you sure you want to update your username?")
                        .setPositiveButton("Confirm", (dialog, which) -> {
                            setInProgress(true);
                            updateUsername(newUsername);
                            usernameInput.setEnabled(false);
                            usernameEditIcon.setImageResource(R.drawable.baseline_edit_24);
                        })
                        .setNegativeButton("Cancel", (dialog, which) -> {
                            usernameInput.setEnabled(false);
                            usernameEditIcon.setImageResource(R.drawable.baseline_edit_24);
                        })
                        .show();
            }
        });

        final boolean[] isPasswordVisible = {false};

        passwordEyeIcon.setOnClickListener(v -> {
            isPasswordVisible[0] = !isPasswordVisible[0];
            if (isPasswordVisible[0]) {
                passwordInput.setInputType(InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                passwordEyeIcon.setImageResource(R.drawable.baseline_remove_red_eye_24);
            } else {
                passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                passwordEyeIcon.setImageResource(R.drawable.baseline_visibility_off_24);
            }
            passwordInput.setSelection(passwordInput.getText().length());
        });

        passwordEditIcon.setOnClickListener(v -> {
            if (!passwordInput.isEnabled()) {
                passwordInput.setEnabled(true);
                passwordInput.requestFocus();
                passwordInput.setSelection(passwordInput.getText().length());
                currentPasswordInput.setVisibility(View.VISIBLE); // Show current password input
                passwordEditIcon.setImageResource(R.drawable.baseline_done_24);
            } else {
                String newPassword = passwordInput.getText().toString().trim();
                String currentPassword = currentPasswordInput.getText().toString().trim();

                if (newPassword.length() < 8) {
                    passwordInput.setError("Password must be at least 8 characters");
                    return;
                }
                if (currentPassword.isEmpty()) {
                    currentPasswordInput.setError("Please enter current password");
                    return;
                }

                new AlertDialog.Builder(getContext())
                        .setTitle("Update Password?")
                        .setMessage("Are you sure you want to update your password?")
                        .setPositiveButton("Save", (dialog, which) -> {
                            setInProgress(true);
                            updatePassword(currentPassword, newPassword);
                            passwordInput.setEnabled(false);
                            currentPasswordInput.setVisibility(View.GONE); // Hide after update
                            passwordEditIcon.setImageResource(R.drawable.baseline_edit_24);
                        })
                        .setNegativeButton("Cancel", (dialog, which) -> {
                            passwordInput.setEnabled(false);
                            currentPasswordInput.setVisibility(View.GONE);
                            passwordEditIcon.setImageResource(R.drawable.baseline_edit_24);
                        })
                        .show();
            }
        });

        deleteAccountBtn.setOnClickListener(v -> showDeleteConfirmation());

        return view;
    }

    private void checkPermissionAndOpenImagePicker() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    requireActivity(),
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    STORAGE_PERMISSION_CODE
            );
        } else {
            openImagePicker();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openImagePicker();
            } else {
                AndroidUtil.showToast(getContext(), "Permission required to select images");
            }
        }
    }

    private void openImagePicker() {
        imagePickerLauncher.launch("image/*");
    }

    private void uploadImageToFirebase() {
        if (!isAdded() || selectedImageUri == null) return;

        setInProgress(true);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            setInProgress(false);
            return;
        }

        StorageReference fileReference = storageReference
                .child("profile_pics")
                .child(user.getUid() + ".jpg");

        fileReference.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    if (!isAdded()) return;

                    fileReference.getDownloadUrl().addOnSuccessListener(uri -> {
                        if (!isAdded()) return;
                        updateProfilePictureUrl(uri.toString());
                    });
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    setInProgress(false);
                    AndroidUtil.showToast(getContext(), "Upload failed: " + e.getMessage());
                });
    }

    private void updateProfilePictureUrl(String imageUrl) {
        if (!isAdded()) return;

        FirebaseUtil.currentUserDetails().update("profilePicUrl", imageUrl)
                .addOnCompleteListener(task -> {
                    if (!isAdded()) return;

                    setInProgress(false);
                    if (task.isSuccessful()) {
                        AndroidUtil.showToast(getContext(), "Profile picture updated!");
                        loadProfileImage(imageUrl);

                        if (currentUserModel != null) {
                            currentUserModel.setProfilePicUrl(imageUrl);
                        }
                    } else {
                        AndroidUtil.showToast(getContext(), "Failed to update profile picture");
                    }
                });
    }

    private void loadProfileImage(String imageUrl) {
        if (!isAdded() || getContext() == null) {
            return; // Fragment is not attached anymore
        }

        try {
            Glide.with(requireContext())
                    .load(imageUrl)
                    .placeholder(R.drawable.changeimg)
                    .circleCrop()
                    .into(profilePic);
        } catch (IllegalStateException e) {
            Log.e("ProfileFragment", "Error loading image: " + e.getMessage());
        }
    }


    private void showDeleteConfirmation() {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to permanently delete your account?")
                .setPositiveButton("Delete", (dialog, which) -> deleteAccount())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAccount() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return;

        // 1. Delete Firestore user
        FirebaseUtil.currentUserDetails().delete().addOnSuccessListener(aVoid -> {
            // 2. Delete Realtime Database user
            FirebaseUtil.allUserDatabaseReference().child(user.getUid()).removeValue().addOnCompleteListener(rtdbTask -> {
                // 3. Re-authenticate if needed
                user.delete().addOnCompleteListener(authTask -> {
                    if (authTask.isSuccessful()) {
                        AndroidUtil.showToast(getContext(), "Account deleted successfully.");

                        // Clear the Firebase session
                        FirebaseAuth.getInstance().signOut();

                        // Navigate to the login screen
                        Intent intent = new Intent(getContext(), loginActivity.class); // Make sure LoginActivity is your login activity class
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clears all activities and starts LoginActivity
                        startActivity(intent);
                        getActivity().finish(); // Finish the current activity (optional, depends on your use case)
                    } else {
                        AndroidUtil.showToast(getContext(), "Failed to delete from Authentication.");
                    }
                });
            });
        });
    }


    void updateUsername(String newUsername) {
        currentUserModel.setUsername(newUsername);
        FirebaseUtil.currentUserDetails().set(currentUserModel)
                .addOnCompleteListener(task -> {
                    setInProgress(false);
                    if (task.isSuccessful()) {
                        AndroidUtil.showToast(getContext(), "Username updated successfully!");
                    } else {
                        AndroidUtil.showToast(getContext(), "Failed to update username.");
                    }
                });
    }

    private void updatePassword(String currentPassword, String newPassword) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) {
            setInProgress(false);
            AndroidUtil.showToast(getContext(), "User not logged in.");
            return;
        }

        FirebaseAuth auth = FirebaseAuth.getInstance();

        // Step 1: Reauthenticate the user
        auth.signInWithEmailAndPassword(user.getEmail(), currentPassword)
                .addOnCompleteListener(reauthTask -> {
                    if (reauthTask.isSuccessful()) {
                        // Step 2: Update password in Firebase Authentication
                        user.updatePassword(newPassword)
                                .addOnCompleteListener(updateTask -> {
                                    if (updateTask.isSuccessful()) {
                                        // Step 3: Also update password in Firestore (not secure for production)
                                        FirebaseUtil.currentUserDetails().update("password", newPassword)
                                                .addOnCompleteListener(firestoreUpdate -> {
                                                    setInProgress(false);
                                                    if (firestoreUpdate.isSuccessful()) {
                                                        AndroidUtil.showToast(getContext(), "Password updated successfully.");
                                                    } else {
                                                        AndroidUtil.showToast(getContext(), "Password updated, but failed to save in Firestore.");
                                                    }
                                                });
                                    } else {
                                        setInProgress(false);
                                        AndroidUtil.showToast(getContext(), "Password update failed: " + updateTask.getException().getMessage());
                                    }
                                });
                    } else {
                        setInProgress(false);
                        AndroidUtil.showToast(getContext(), "Current password is incorrect.");
                    }
                });
    }


    private void updatePassword(String newPassword) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            user.updatePassword(newPassword)
                    .addOnCompleteListener(task -> {
                        setInProgress(false);
                        if (task.isSuccessful()) {
                            AndroidUtil.showToast(getContext(), "Password updated successfully.");
                        } else {
                            AndroidUtil.showToast(getContext(), "Failed to update password: " + task.getException().getMessage());
                        }
                    });
        } else {
            setInProgress(false);
            AndroidUtil.showToast(getContext(), "User not logged in.");
        }
    }




    void updateBtnClick() {
        String newUsername = usernameInput.getText().toString().trim();
        String newPassword = passwordInput.getText().toString().trim();

        if (newUsername.isEmpty() || newUsername.length() < 3) {
            usernameInput.setError("Username must be at least 3 characters");
            return;
        }

        if (!newPassword.isEmpty() && newPassword.length() < 8) {
            passwordInput.setError("Password must be at least 8 characters");
            return;
        }

        currentUserModel.setUsername(newUsername);
        updateToFirestore(newPassword);
    }

    void updateToFirestore(String newPassword) {
        FirebaseUtil.currentUserDetails().set(currentUserModel).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (!newPassword.isEmpty()) {
                    updatePassword(newPassword);
                } else {
                    setInProgress(false);
                    AndroidUtil.showToast(getContext(), "Profile updated.");
                }
            } else {
                setInProgress(false);
                AndroidUtil.showToast(getContext(), "Update failed.");
            }
        });
    }

    void getUserData() {
        if (!isAdded()) return;

        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser != null && emailInput != null) {
            emailInput.setText(firebaseUser.getEmail());
        }

        FirebaseUtil.currentUserDetails().get().addOnCompleteListener(task -> {
            if (!isAdded()) return;

            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document.exists()) {
                    currentUserModel = document.toObject(UserModel.class);
                    if (currentUserModel != null) {
                        if (usernameInput != null) usernameInput.setText(currentUserModel.getUsername());
                        if (passwordInput != null) passwordInput.setText("");

                        if (currentUserModel.getProfilePicUrl() != null &&
                                !currentUserModel.getProfilePicUrl().isEmpty()) {
                            loadProfileImage(currentUserModel.getProfilePicUrl());
                        }
                    }
                }
            } else {
                if (isAdded()) {
                    AndroidUtil.showToast(getContext(), "Failed to fetch data.");
                }
            }
            if (isAdded()) {
                setInProgress(false);
            }
        });
    }

    void setInProgress(boolean inProgress) {
        progressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
    }
}
