package com.example.eyesee;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    public interface OnChatClickListener {
        void onChatClick(String username);
    }

    private final List<String> chatList = new ArrayList<>(); // usernames
    private final OnChatClickListener listener;

    public ChatListAdapter(OnChatClickListener listener) {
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
        String username = chatList.get(position);
        holder.usernameTextView.setText(username);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onChatClick(username);
        });
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    public void updateChatList(List<String> newList) {
        chatList.clear();
        chatList.addAll(newList);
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