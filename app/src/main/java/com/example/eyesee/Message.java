package com.example.eyesee;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Model class representing a chat message.
 */
public class Message {

    private String senderId;
    private String text;
    private long timestamp;

    /**
     * Default constructor required for Firebase deserialization.
     */
    public Message() {
        // Default constructor for Firebase
    }

    /**
     * Constructs a new Message instance.
     *
     * @param senderId  the ID of the sender
     * @param text      the message content
     * @param timestamp the message timestamp in milliseconds
     */
    public Message(@Nullable String senderId, @Nullable String text, long timestamp) {
        this.senderId = senderId;
        this.text = text;
        this.timestamp = timestamp;
    }

    @Nullable
    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(@Nullable String senderId) {
        this.senderId = senderId;
    }

    @Nullable
    public String getText() {
        return text;
    }

    public void setText(@Nullable String text) {
        this.text = text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    @NonNull
    @Override
    public String toString() {
        return "Message{" +
                "senderId='" + senderId + '\'' +
                ", text='" + text + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (this == o) return true;
        if (!(o instanceof Message)) return false;
        Message message = (Message) o;
        return timestamp == message.timestamp &&
                Objects.equals(senderId, message.senderId) &&
                Objects.equals(text, message.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(senderId, text, timestamp);
    }
}
