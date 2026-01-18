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
    private View homeContent;
    private View fragmentContainer;
    private FloatingActionButton fabNewChat;
    private RecyclerView chatListRecyclerView;
    private ChatListAdapter chatListAdapter;
    private List<String> chatList = new ArrayList<>();  // List of UIDs (chat partners)

    private fragment_contacts contactsFragment;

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
        chatListAdapter = new ChatListAdapter(chatList, this);
        chatListRecyclerView.setAdapter(chatListAdapter);

        // First fetch current user's username from Firebase DB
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
                selectedFragment = new fragment_settings();
            }

            if (selectedFragment != null) {
                showFragment(selectedFragment);
                return true;
            }

            return false;
        });

        fabNewChat.setOnClickListener(v -> {
            if (contactsFragment != null && contactsFragment.isVisible()) {
                String selectedContact = contactsFragment.getSelectedContactUsername();
                if (selectedContact != null && !selectedContact.isEmpty()) {
                    onContactClick(selectedContact);
                } else {
                    Toast.makeText(this, "Please select a contact from the list", Toast.LENGTH_SHORT).show();
                }
            } else {
                if (contactsFragment == null) {
                    contactsFragment = new fragment_contacts();
                    contactsFragment.setContactSelectionListener(this::onContactClick);
                }
                showFragment(contactsFragment);
                bottomNavigationView.setSelectedItemId(R.id.nav_contacts);
            }
        });
    }

    private void fetchCurrentUsername() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            // No logged-in user, handle appropriately (e.g. send to login screen)
            Toast.makeText(this, "No user logged in", Toast.LENGTH_LONG).show();
            return;
        }

        DatabaseReference userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid())
                .child("username");

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String fetchedUsername = snapshot.getValue(String.class);
                if (fetchedUsername != null && !fetchedUsername.isEmpty()) {
                    currentUsername = fetchedUsername;
                } else {
                    currentUsername = getUsernameFromEmail(currentUser.getEmail());
                }

                // Now initialize chat list reference and load chats
                chatListRef = FirebaseDatabase.getInstance().getReference("chatLists").child(currentUsername);
                loadChatList();
                showHome();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Failed to fetch username, fallback to email-based username or "unknown"
                currentUsername = getUsernameFromEmail(currentUser.getEmail());
                chatListRef = FirebaseDatabase.getInstance().getReference("chatLists").child(currentUsername);
                loadChatList();
                showHome();
            }
        });
    }

    private String getUsernameFromEmail(String email) {
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf("@"));
        }
        return "unknown";
    }

    private void showHome() {
        fragmentContainer.setVisibility(View.GONE);
        homeContent.setVisibility(View.VISIBLE);
        fabNewChat.setVisibility(View.VISIBLE);

        // Clear fragment container by showing an empty fragment placeholder
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new Fragment())
                .commit();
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
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");

        usersRef.orderByChild("username").equalTo(contactUsername)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            for (DataSnapshot userSnap : snapshot.getChildren()) {
                                String contactUid = userSnap.getKey(); // Contact UID

                                if (contactUid != null && !chatList.contains(contactUid)) {
                                    chatList.add(contactUid);
                                    chatListAdapter.notifyItemInserted(chatList.size() - 1);
                                    saveChatToFirebase(contactUid);
                                }

                                Intent intent = new Intent(MainActivity.this, ChatActivity.class);
                                intent.putExtra("current_username", currentUsername);
                                intent.putExtra("chat_username", contactUsername);
                                intent.putExtra("chat_uid", contactUid);
                                startActivity(intent);
                                break; // Only one expected
                            }
                        } else {
                            Toast.makeText(MainActivity.this, "User not found", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(MainActivity.this, "Failed to fetch user info", Toast.LENGTH_SHORT).show();
                    }
                });

        bottomNavigationView.setSelectedItemId(R.id.nav_home);
        showHome();
    }

    private void saveChatToFirebase(String uid) {
        chatListRef.child(uid).setValue(true);
    }

    private void loadChatList() {
        chatListListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                chatList.clear();
                for (DataSnapshot snap : snapshot.getChildren()) {
                    String uid = snap.getKey();
                    if (uid != null) {
                        chatList.add(uid);
                    }
                }
                chatListAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Failed to load chat list", Toast.LENGTH_SHORT).show();
            }
        };

        chatListRef.addValueEventListener(chatListListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (chatListListener != null && chatListRef != null) {
            chatListRef.removeEventListener(chatListListener);
        }
    }

    @Override
    public void onChatClick(String contactUid) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users").child(contactUid);

        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String contactUsername = snapshot.child("username").getValue(String.class);
                    if (contactUsername == null) {
                        contactUsername = "unknown";
                    }

                    Intent intent = new Intent(MainActivity.this, ChatActivity.class);
                    intent.putExtra("current_username", currentUsername);
                    intent.putExtra("chat_username", contactUsername);
                    intent.putExtra("chat_uid", contactUid);
                    startActivity(intent);
                } else {
                    Toast.makeText(MainActivity.this, "User info not found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Failed to fetch user info", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
