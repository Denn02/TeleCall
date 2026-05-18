package com.example.eyesee;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ContactsAdapter extends RecyclerView.Adapter<ContactsAdapter.ContactViewHolder> {

    private final List<String> contactsList;
    private final OnContactDeleteListener deleteListener;
    private final OnContactClickListener clickListener;

    // Interface for handling deletion
    public interface OnContactDeleteListener {
        void onContactDelete(String username, int position);
    }

    // Interface for contact click (e.g., to start chat)
    public interface OnContactClickListener {
        void onContactClick(String username);
    }

    public ContactsAdapter(List<String> contactsList,
                           OnContactDeleteListener deleteListener,
                           OnContactClickListener clickListener) {
        this.contactsList = contactsList;
        this.deleteListener = deleteListener;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.contact_item, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        String username = contactsList.get(position);
        holder.usernameTextView.setText(username);

        // Delete button click handler
        holder.btnDeleteContact.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onContactDelete(username, holder.getAdapterPosition());
            }
        });

        // Item click handler (e.g. to start chat)
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onContactClick(username);
            }
        });
    }

    @Override
    public int getItemCount() {
        return contactsList != null ? contactsList.size() : 0;
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        TextView usernameTextView;
        ImageButton btnDeleteContact;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            usernameTextView = itemView.findViewById(R.id.tvContactUsername);
            btnDeleteContact = itemView.findViewById(R.id.btnDeleteContact);
        }
    }
}
