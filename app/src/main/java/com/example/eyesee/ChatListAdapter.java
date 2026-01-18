package com.example.eyesee;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    /**
     * Listener interface for click events on chat items.
     * Passes the contact UID associated with the chat.
     */
    public interface OnChatClickListener {
        void onChatClick(String contactUid);
    }

    private final List<String> chatList; // List of contact UIDs
    private final OnChatClickListener listener;

    public ChatListAdapter(List<String> chatList, OnChatClickListener listener) {
        this.chatList = chatList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        String contactUid = chatList.get(position);

        // For now, display UID (you might want to load/display username or profile pic asynchronously)
        holder.usernameTextView.setText(contactUid);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChatClick(contactUid);
            }
        });
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    /**
     * Updates the chat list with a new list and refreshes the adapter.
     * @param newChatList New list of contact UIDs
     */
    public void updateChatList(List<String> newChatList) {
        chatList.clear();
        chatList.addAll(newChatList);
        notifyDataSetChanged();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {

        TextView usernameTextView;
        ImageView profileImageView;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            usernameTextView = itemView.findViewById(R.id.textUsername);
            profileImageView = itemView.findViewById(R.id.imageProfile);
        }
    }
}
