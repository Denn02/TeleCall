package com.example.eyesee;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.ArrayList;
import java.util.List;

public class fragment_contacts extends Fragment implements ContactsAdapter.OnContactDeleteListener {

    private EditText etAddContactUsername;
    private Button btnAddContact;
    private RecyclerView contactsRecyclerView;

    private ContactsAdapter contactsAdapter;
    private List<String> contactsList = new ArrayList<>();

    private DatabaseReference usersRef;
    private DatabaseReference contactsRef;
    private DatabaseReference chatListRef;

    private String currentUserUsername;
    private String selectedContactUsername = null;

    public interface ContactSelectionListener {
        void onContactSelected(String contactUsername);
    }

    private ContactSelectionListener selectionListener;

    public void setContactSelectionListener(ContactSelectionListener listener) {
        this.selectionListener = listener;
    }

    public fragment_contacts() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_contacts, container, false);

        etAddContactUsername = view.findViewById(R.id.etAddContactUsername);
        btnAddContact = view.findViewById(R.id.btnAddContact);
        contactsRecyclerView = view.findViewById(R.id.contactsRecyclerView);

        contactsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        contactsAdapter = new ContactsAdapter(
                contactsList,
                this,
                contact -> {
                    selectedContactUsername = contact; // Track selected
                    if (selectionListener != null) {
                        selectionListener.onContactSelected(contact);
                    }
                });

        contactsRecyclerView.setAdapter(contactsAdapter);

        usersRef = FirebaseDatabase.getInstance().getReference("users");
        currentUserUsername = getCurrentUsername();
        contactsRef = FirebaseDatabase.getInstance().getReference("contacts").child(currentUserUsername);
        chatListRef = FirebaseDatabase.getInstance().getReference("chatLists").child(currentUserUsername);

        loadContacts();

        // Disable add button if user tries to enter own username
        etAddContactUsername.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String input = s.toString().trim();
                btnAddContact.setEnabled(!input.equalsIgnoreCase(currentUserUsername) && !input.isEmpty());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnAddContact.setOnClickListener(v -> {
            String usernameToAdd = etAddContactUsername.getText().toString().trim();

            if (TextUtils.isEmpty(usernameToAdd)) {
                etAddContactUsername.setError("Enter a username");
                return;
            }

            if (usernameToAdd.equalsIgnoreCase(currentUserUsername)) {
                etAddContactUsername.setError("You cannot add yourself");
                return;
            }

            addContact(usernameToAdd);
        });

        return view;
    }

    private String getCurrentUsername() {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
            if (email != null && email.contains("@")) {
                return email.substring(0, email.indexOf("@"));
            }
        }
        return "";
    }

    private void loadContacts() {
        contactsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                contactsList.clear();
                for (DataSnapshot contactSnap : snapshot.getChildren()) {
                    String contactUsername = contactSnap.getKey();
                    if (contactUsername != null) {
                        contactsList.add(contactUsername);
                    }
                }
                contactsAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Failed to load contacts: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addContact(String usernameToAdd) {
        // Check for duplicates
        for (String contact : contactsList) {
            if (contact.equalsIgnoreCase(usernameToAdd)) {
                Toast.makeText(getContext(), "Contact already added", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Verify user exists
        usersRef.orderByChild("username").equalTo(usernameToAdd)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            contactsRef.child(usernameToAdd).setValue(true)
                                    .addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            contactsList.add(usernameToAdd);
                                            contactsAdapter.notifyItemInserted(contactsList.size() - 1);
                                            etAddContactUsername.setText("");
                                            Toast.makeText(getContext(), "Contact added", Toast.LENGTH_SHORT).show();
                                        } else {
                                            Toast.makeText(getContext(), "Failed to add contact", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        } else {
                            Toast.makeText(getContext(), "User not found", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(getContext(), "Database error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onContactDelete(String username, int position) {
        // Remove from contacts node
        contactsRef.child(username).removeValue()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Remove from chat list node
                        chatListRef.child(username).removeValue();

                        contactsList.remove(position);
                        contactsAdapter.notifyItemRemoved(position);

                        if (username.equals(selectedContactUsername)) {
                            selectedContactUsername = null;
                        }
                        Toast.makeText(getContext(), "Contact and chat deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Failed to delete contact", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    public String getSelectedContactUsername() {
        return selectedContactUsername;
    }

    public void promptContactSelection() {
        if (contactsList.isEmpty()) {
            Toast.makeText(getContext(), "No contacts available", Toast.LENGTH_SHORT).show();
        } else {
            contactsRecyclerView.scrollToPosition(0);
            Toast.makeText(getContext(), "Please select a contact", Toast.LENGTH_SHORT).show();
        }
    }
}