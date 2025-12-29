package denys.sazonenko.miragelinkmessager.data.supabase.api;

import java.util.List;

import denys.sazonenko.miragelinkmessager.model.Chat;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ChatsApi {

    @GET("rest/v1/chats")
    Call<List<Chat>> getChatDetails(
            @Query("id") String chatIdFilter, // e.g., "eq.<UUID>"
            @Query("select") String select // e.g., "*,chat_members(profile_id,profile(username))"
    );
}