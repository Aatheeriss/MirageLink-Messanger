package denys.sazonenko.miragelinkmessager.data.repo;

import android.util.Log;

import java.util.List;

import denys.sazonenko.miragelinkmessager.data.supabase.api.ChatsApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.RpcApi;
import denys.sazonenko.miragelinkmessager.model.Chat;
import denys.sazonenko.miragelinkmessager.model.Profile;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatRepository {
    private static final String TAG = "ChatRepository";

    private final RpcApi rpcApi;
    private final ChatsApi chatsApi;
    private final String currentUserId;

    public interface ChatCreationCallback {
        void onSuccess(String chatId);
        void onError(String message);
    }

    public interface ChatDetailsCallback {
        void onSuccess(Chat chat);
        void onError(String message);
    }

    public ChatRepository(RpcApi rpcApi, ChatsApi chatsApi, String currentUserId) {
        this.rpcApi = rpcApi;
        this.chatsApi = chatsApi;
        this.currentUserId = currentUserId;
    }

    public void createDirectChat(String targetUserId, ChatCreationCallback callback) {
        // The Supabase function 'create_direct_chat' now uses auth.uid() for the current user's ID.
        // We only need to provide the 'other_user_id'.
        RpcApi.CreateDirectChatRequest request = new RpcApi.CreateDirectChatRequest(targetUserId);

        rpcApi.createDirectChat(request).enqueue(new Callback<String>() {
            @Override
            public void onResponse(Call<String> call, Response<String> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    String errorBody = "";
                    try {
                        if (response.errorBody() != null) {
                            errorBody = response.errorBody().string();
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing error body: " + e.getMessage());
                    }
                    callback.onError("Failed to create chat: HTTP " + response.code() + " - " + errorBody);
                    return;
                }
                callback.onSuccess(response.body()); // response.body() is now the chatId (String)
            }

            @Override
            public void onFailure(Call<String> call, Throwable t) {
                callback.onError("Failed to create chat: " + t.getMessage());
            }
        });
    }

    public void getChatDetails(String chatId, ChatDetailsCallback cb) {
        if (chatId == null || chatId.isEmpty()) {
            cb.onError("Chat ID is not available.");
            return;
        }

        // Select chat details, including chat_members and their associated profiles (username)
        chatsApi.getChatDetails("eq." + chatId, "*,chat_members(user_id,profiles(username))")
                .enqueue(new Callback<List<Chat>>() {
                    @Override
                    public void onResponse(Call<List<Chat>> call, Response<List<Chat>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            cb.onSuccess(response.body().get(0)); // Expecting a single chat
                        } else {
                            Log.e(TAG, "Failed to load chat details: HTTP " + response.code());
                            cb.onError("Failed to load chat details: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Chat>> call, Throwable t) {
                        Log.e(TAG, "Error loading chat details: " + t.getMessage(), t);
                        cb.onError("Error loading chat details: " + t.getMessage());
                    }
                });
    }
}