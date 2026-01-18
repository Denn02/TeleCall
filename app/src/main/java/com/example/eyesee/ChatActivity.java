package com.example.eyesee;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private EditText editTextMessage;
    private Button buttonSend;

    private ChatAdapter chatAdapter;
    private final List<Message> messageList = new ArrayList<>();
    private Map<String, String> userNamesMap = new HashMap<>();

    private String currentUserUid;
    private String currentUsername;

    private String chatUserUid;
    private String chatUsername;

    private DatabaseReference messagesRef;

    private ChildEventListener messagesListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentUserUid = firebaseUser.getUid();

        currentUsername = getIntent().getStringExtra("current_username");
        chatUsername = getIntent().getStringExtra("chat_username");
        chatUserUid = getIntent().getStringExtra("chat_uid");

        if (TextUtils.isEmpty(currentUsername) || TextUtils.isEmpty(chatUsername) || TextUtils.isEmpty(chatUserUid)) {
            Toast.makeText(this, "Missing required user info", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_chat);

        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(chatUsername);  // Show chat username as title
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBarsInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBarsInsets.left, systemBarsInsets.top, systemBarsInsets.right, systemBarsInsets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        recyclerView = findViewById(R.id.recyclerViewMessages);
        editTextMessage = findViewById(R.id.editTextMessage);
        buttonSend = findViewById(R.id.buttonSend);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerView.setLayoutManager(layoutManager);

        // Initialize adapter with empty userNamesMap for now
        chatAdapter = new ChatAdapter(messageList, currentUserUid, userNamesMap);
        recyclerView.setAdapter(chatAdapter);

        String chatRoomId = getChatRoomId(currentUsername, chatUsername);
        messagesRef = FirebaseDatabase.getInstance()
                .getReference("chats")
                .child(chatRoomId)
                .child("messages");

        buttonSend.setOnClickListener(v -> {
            String msg = editTextMessage.getText().toString().trim();
            if (!TextUtils.isEmpty(msg)) {
                buttonSend.setEnabled(false); // prevent double send
                sendMessage(msg);
            }
        });

        // Load usernames first, then load chat messages
        loadUserNames();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Back arrow pressed
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadUserNames() {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                Map<String, String> newUserNamesMap = new HashMap<>();
                for (DataSnapshot userSnap : snapshot.getChildren()) {
                    String uid = userSnap.getKey();
                    String username = userSnap.child("username").getValue(String.class);
                    if (uid != null && username != null) {
                        newUserNamesMap.put(uid, username);
                    }
                }
                userNamesMap.clear();
                userNamesMap.putAll(newUserNamesMap);

                // Update adapter with new usernames
                chatAdapter.updateUserNames(userNamesMap);

                // Now load messages (after usernames to ensure names appear)
                loadChatMessages();
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(ChatActivity.this, "Failed to load usernames", Toast.LENGTH_SHORT).show();

                // Even if failed, load messages anyway
                loadChatMessages();
            }
        });
    }

    private String getChatRoomId(String user1, String user2) {
        return user1.compareTo(user2) < 0 ? user1 + "_" + user2 : user2 + "_" + user1;
    }

    private void sendMessage(String msgText) {
        Message message = new Message(currentUserUid, msgText, System.currentTimeMillis());
        messagesRef.push().setValue(message).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                editTextMessage.setText("");
            } else {
                Toast.makeText(ChatActivity.this, "Failed to send message", Toast.LENGTH_SHORT).show();
            }
            buttonSend.setEnabled(true);
        });
    }

    private void loadChatMessages() {
        if (messagesListener != null) {
            messagesRef.removeEventListener(messagesListener);
        }
        messagesListener = new ChildEventListener() {
            @Override
            public void onChildAdded(DataSnapshot snapshot, String previousChildName) {
                Message message = snapshot.getValue(Message.class);
                if (message != null) {
                    messageList.add(message);
                    chatAdapter.notifyItemInserted(messageList.size() - 1);
                    recyclerView.scrollToPosition(messageList.size() - 1);
                }
            }
            @Override public void onChildChanged(DataSnapshot snapshot, String previousChildName) {}
            @Override public void onChildRemoved(DataSnapshot snapshot) {}
            @Override public void onChildMoved(DataSnapshot snapshot, String previousChildName) {}
            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(ChatActivity.this, "Failed to load messages: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        messagesRef.addChildEventListener(messagesListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (messagesListener != null) {
            messagesRef.removeEventListener(messagesListener);
        }
    }
}
