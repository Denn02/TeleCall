package com.example.eyesee;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

public class fragment_settings extends Fragment {

    private TextView textViewUserName;
    private Button buttonLogout;

    private FirebaseAuth mAuth;
    private DatabaseReference usersRef;

    public fragment_settings() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        textViewUserName = view.findViewById(R.id.textViewUserName);
        buttonLogout = view.findViewById(R.id.buttonLogout);

        mAuth = FirebaseAuth.getInstance();

        setupUserName();

        buttonLogout.setOnClickListener(v -> logoutUser());

        return view;
    }

    private void setupUserName() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            textViewUserName.setText("Not logged in");
            return;
        }

        String email = currentUser.getEmail();

        if (email == null || !email.contains("@")) {
            textViewUserName.setText("Welcome, User");
            return;
        }

        String usernameKey = email.substring(0, email.indexOf('@')); // e.g. "dialoma"

        usersRef = FirebaseDatabase.getInstance().getReference("Users").child(usernameKey);

        usersRef.child("name").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String name = snapshot.getValue(String.class);

                if (name != null && !name.trim().isEmpty()) {
                    textViewUserName.setText("Welcome, " + name);
                } else {
                    textViewUserName.setText("Welcome, User");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(requireContext(), "Failed to load user name.", Toast.LENGTH_SHORT).show();
                textViewUserName.setText("Welcome, User");
            }
        });
    }

    private void logoutUser() {
        mAuth.signOut();
        Toast.makeText(requireContext(), "Logged out", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(requireActivity(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        requireActivity().finish();
    }
}
