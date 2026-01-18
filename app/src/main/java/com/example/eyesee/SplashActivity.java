package com.example.eyesee;

import static androidx.core.content.ContextCompat.startActivity;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseAuth mAuth = FirebaseAuth.getInstance();

        if (mAuth.getCurrentUser() != null) {
            // User is logged in, go to main screen
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
        } else {
            // User not logged in, go to login
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
        }

        finish(); // close splash screen
    }
}

