package denys.sazonenko.miragelinkmessager.model;

import com.google.gson.annotations.SerializedName;

public class ChatMember {
    @SerializedName("chat_id")
    public String chatId;
    @SerializedName("profile_id")
    public String profileId;
    public Profile profile; // Joined profile data

    public ChatMember(String chatId, String profileId) {
        this.chatId = chatId;
        this.profileId = profileId;
    }
}