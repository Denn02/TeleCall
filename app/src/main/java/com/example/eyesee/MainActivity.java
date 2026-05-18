package com.example.eyesee;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ContactsAdapter.OnContactClickListener, ChatListAdapter.OnChatClickListener {

    private BottomNavigationView bottomNavigationView;
    private View homeContent, fragmentContainer;
    private FloatingActionButton fabNewChat;
    private RecyclerView chatListRecyclerView;
    private ChatListAdapter chatListAdapter;

    private fragment_contacts contactsFragment;
    private fragment_settings settingsFragment;


    private DatabaseReference chatListRef;
    private ValueEventListener chatListListener;

    private String currentUsername = "unknown";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigationView = findViewById(R.id.bottomNav);
        homeContent = findViewById(R.id.home_content);
        fragmentContainer = findViewById(R.id.fragment_container);
        fabNewChat = findViewById(R.id.fabNewChat);
        chatListRecyclerView = findViewById(R.id.chatRecyclerView);

        chatListRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatListAdapter = new ChatListAdapter(usernames -> onChatClick(usernames));
        chatListRecyclerView.setAdapter(chatListAdapter);

        fetchCurrentUsername();

        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                showHome();
                return true;
            }

            Fragment selectedFragment = null;

            if (itemId == R.id.nav_contacts) {
                if (contactsFragment == null) {
                    contactsFragment = new fragment_contacts();
                    contactsFragment.setContactSelectionListener(this::onContactClick);
                }
                selectedFragment = contactsFragment;
            } else if (itemId == R.id.nav_settings) {
                if (settingsFragment == null) settingsFragment = new fragment_settings();
                selectedFragment = settingsFragment;
            }

            if (selectedFragment != null) {
                showFragment(selectedFragment);
                return true;
            }

            return false;
        });

        fabNewChat.setOnClickListener(v -> {
            if (contactsFragment == null) {
                contactsFragment = new fragment_contacts();
                contactsFragment.setContactSelectionListener(this::onContactClick);
            }
            showFragment(contactsFragment);
            bottomNavigationView.setSelectedItemId(R.id.nav_contacts);
        });
    }

    private void fetchCurrentUsername() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "No logged in user", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.orderByChild("email").equalTo(user.getEmail())
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            for (DataSnapshot userSnap : snapshot.getChildren()) {
                                String username = userSnap.child("username").getValue(String.class);
                                if (username != null) currentUsername = username;
                                break;
                            }
                        }

                        chatListRef = FirebaseDatabase.getInstance()
                                .getReference("chatLists")
                                .child(currentUsername);
                        loadChatList();
                        showHome();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MainActivity.this, "Failed to fetch username", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showHome() {
        fragmentContainer.setVisibility(View.GONE);
        homeContent.setVisibility(View.VISIBLE);
        fabNewChat.setVisibility(View.VISIBLE);
    }

    private void showFragment(Fragment fragment) {
        homeContent.setVisibility(View.GONE);
        fragmentContainer.setVisibility(View.VISIBLE);
        fabNewChat.setVisibility(fragment instanceof fragment_contacts ? View.VISIBLE : View.GONE);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    @Override
    public void onContactClick(String contactUsername) {
        // Add to contacts
        DatabaseReference contactsRef = FirebaseDatabase.getInstance().getReference("contacts");
        contactsRef.child(currentUsername).child(contactUsername).setValue(true);
        contactsRef.child(contactUsername).child(currentUsername).setValue(true);

        // Add to chat list
        chatListRef.child(contactUsername).setValue(true);

        // Open chat activity
        onChatClick(contactUsername);
    }

    private void loadChatList() {
        chatListListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> usernames = new ArrayList<>();
                for (DataSnapshot snap : snapshot.getChildren()) {
                    String username = snap.getKey(); // username is the key
                    if (username != null) usernames.add(username);
                }
                chatListAdapter.updateChatList(usernames);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        };
        chatListRef.addValueEventListener(chatListListener); // auto refresh on data change
    }

    @Override
    public void onChatClick(String contactUsername) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra("current_username", currentUsername);
        intent.putExtra("chat_username", contactUsername);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatListListener != null && chatListRef != null) {
            chatListRef.removeEventListener(chatListListener);
        }
    }
}