package denys.sazonenko.miragelinkmessager.model;

import com.google.gson.annotations.SerializedName;

public class Profile {
    public String id;
    public String username;
    @SerializedName("avatar_url")
    public String avatar_url;
}