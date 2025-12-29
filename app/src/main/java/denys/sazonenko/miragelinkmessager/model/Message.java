package denys.sazonenko.miragelinkmessager.model;

import com.google.gson.annotations.SerializedName;

public class Message {
    public String id;
    @SerializedName("chat_id")
    public String chatId;
    @SerializedName("sender_id")
    public Profile sender; // Changed from String senderId to Profile sender
    @SerializedName("body")
    public String body;
    @SerializedName("created_at")
    public String createdAt;
}