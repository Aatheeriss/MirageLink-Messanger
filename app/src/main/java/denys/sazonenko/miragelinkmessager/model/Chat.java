package denys.sazonenko.miragelinkmessager.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Chat {
    public String id;
    @SerializedName("created_at")
    public String createdAt;
    @SerializedName("chat_members")
    public List<ChatMember> chatMembers;

    // Constructor for creating a new chat (e.g., direct chat)
    public Chat(String id) {
        this.id = id;
    }
}