package com.example.eyesee;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter for displaying chat messages.
 * Shows sent messages aligned right and received messages aligned left.
 * Supports showing usernames based on user ID → display name mapping.
 */
public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private final List<Message> messages;
    private final String currentUserId;
    private Map<String, String> userNames; // Map userId → display name

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

    public ChatAdapter(List<Message> messages, String currentUserId, Map<String, String> userNames) {
        this.messages = messages;
        this.currentUserId = currentUserId;
        this.userNames = userNames;
    }

    public ChatAdapter(List<Message> messages, String currentUserId) {
        this(messages, currentUserId, null);
    }

    @Override
    public int getItemViewType(int position) {
        Message message = messages.get(position);
        return currentUserId.equals(message.getSenderId()) ? VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_SENT) {
            View view = inflater.inflate(R.layout.item_message_sent, parent, false);
            return new SentMessageViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_message_received, parent, false);
            return new ReceivedMessageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messages.get(position);
        if (holder instanceof SentMessageViewHolder) {
            ((SentMessageViewHolder) holder).bind(message);
        } else if (holder instanceof ReceivedMessageViewHolder) {
            ((ReceivedMessageViewHolder) holder).bind(message);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * Replace current messages with new list and refresh.
     */
    public void updateMessages(List<Message> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    /**
     * Update user display names and refresh.
     */
    public void updateUserNames(Map<String, String> newUserNames) {
        this.userNames = newUserNames;
        notifyDataSetChanged();
    }

    class SentMessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewMessage, textViewUserName, textViewTimestamp;

        SentMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewMessage = itemView.findViewById(R.id.textViewMessage);
            textViewUserName = itemView.findViewById(R.id.textViewUserName);
            textViewTimestamp = itemView.findViewById(R.id.textViewTimestamp);
        }

        void bind(Message message) {
            textViewMessage.setText(message.getText() != null ? message.getText() : "");

            String name = (userNames != null) ? userNames.get(currentUserId) : null;
            textViewUserName.setText(name != null ? name : "You");

            long timestamp = message.getTimestamp();
            textViewTimestamp.setText(timestamp > 0 ? timeFormat.format(timestamp) : "");
        }
    }

    class ReceivedMessageViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewMessage, textViewUserName, textViewTimestamp;

        ReceivedMessageViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewMessage = itemView.findViewById(R.id.textViewMessage);
            textViewUserName = itemView.findViewById(R.id.textViewUserName);
            textViewTimestamp = itemView.findViewById(R.id.textViewTimestamp);
        }

        void bind(Message message) {
            textViewMessage.setText(message.getText() != null ? message.getText() : "");

            String senderId = message.getSenderId();
            String name = (userNames != null && senderId != null) ? userNames.get(senderId) : null;
            textViewUserName.setText(name != null ? name : "");

            long timestamp = message.getTimestamp();
            textViewTimestamp.setText(timestamp > 0 ? timeFormat.format(timestamp) : "");
        }
    }
}
