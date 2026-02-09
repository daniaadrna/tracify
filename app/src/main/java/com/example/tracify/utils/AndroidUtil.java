package com.example.tracify.utils;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;


import com.example.tracify.model.UserModel;
import com.google.firebase.Timestamp;

public class AndroidUtil {
    public static String userId;
    private static String name;
    private static String email;
    private static String username;
    private static String password;
    private static Timestamp createdTimestamp;

    public static  void showToast(Context context, String message){
    Toast.makeText(context,message,Toast.LENGTH_LONG).show();
}

    public static void passUserModelAsIntent(Intent intent, UserModel model){
        intent.putExtra("email",model.getEmail());
        intent.putExtra("username",model.getUsername());
        intent.putExtra("password",model.getPassword());
    }

    public static UserModel getUserModelFromIntent(Intent intent){
        UserModel userModel = new UserModel(email, username, password, createdTimestamp);
        userModel.setEmail(intent.getStringExtra("email"));
        userModel.setUsername(intent.getStringExtra("username"));
        userModel.setPassword(intent.getStringExtra("password"));
        return userModel;
    }


}
