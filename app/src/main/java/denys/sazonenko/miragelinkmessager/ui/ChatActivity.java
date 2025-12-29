package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.ChatRepository;
import denys.sazonenko.miragelinkmessager.data.repo.ProfileRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ChatsApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.MessagesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ProfilesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.RpcApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.StorageApi;
import denys.sazonenko.miragelinkmessager.model.Chat;
import denys.sazonenko.miragelinkmessager.model.ChatMember;
import denys.sazonenko.miragelinkmessager.model.Message;
import denys.sazonenko.miragelinkmessager.model.Profile;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ChatActivity extends AppCompatActivity {

    private static final String TAG = "ChatActivity";

    private RecyclerView recyclerViewMessages;
    private EditText editTextMessage;
    private Button buttonSend;
    private MessagesAdapter messagesAdapter;

    private String chatId;
    private String currentUserId;
    private MessagesApi messagesApi;

    private ImageView buttonProfileSettings;
    private TextView textViewToolbarTitle;
    private EditText editTextSearchChat;

    private ProfileRepository profileRepository;
    private ChatRepository chatRepository;
    private TokenStorage tokenStorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        buttonProfileSettings = findViewById(R.id.buttonProfileSettings);
        textViewToolbarTitle = findViewById(R.id.textViewToolbarTitle);
        editTextSearchChat = findViewById(R.id.editTextSearchChat);

        // Configure toolbar elements for ChatActivity
        textViewToolbarTitle.setVisibility(View.VISIBLE);
        editTextSearchChat.setVisibility(View.GONE);

        chatId = getIntent().getStringExtra(UsersActivity.EXTRA_CHAT_ID);
        if (chatId == null) {
            Log.e(TAG, "Chat ID not provided. Finishing activity.");
            Toast.makeText(this, "Error: Chat ID missing.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tokenStorage = new TokenStorage(this);
        currentUserId = tokenStorage.getUserId();
        String accessToken = tokenStorage.getAccessToken(); // Needed for ProfileRepository

        if (currentUserId == null || accessToken == null) {
            Log.e(TAG, "Current user ID or Access Token is null. Cannot load messages.");
            Toast.makeText(this, "User not logged in correctly. Please re-login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);
        messagesApi = retrofit.create(MessagesApi.class);

        ProfilesApi profilesApi = retrofit.create(ProfilesApi.class);
        StorageApi storageApi = retrofit.create(StorageApi.class);
        profileRepository = new ProfileRepository(profilesApi, storageApi, currentUserId);

        RpcApi rpcApi = retrofit.create(RpcApi.class);
        ChatsApi chatsApi = retrofit.create(ChatsApi.class);
        chatRepository = new ChatRepository(rpcApi, chatsApi, currentUserId);

        recyclerViewMessages = findViewById(R.id.recyclerViewMessages);
        editTextMessage = findViewById(R.id.editTextMessage);
        buttonSend = findViewById(R.id.buttonSend);

        messagesAdapter = new MessagesAdapter(currentUserId);
        recyclerViewMessages.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewMessages.setAdapter(messagesAdapter);

        loadMessages();
        loadUserProfileForToolbar(); // Load avatar for current user
        loadChatPartnerName(); // Load and display chat partner's name

        buttonSend.setOnClickListener(v -> sendMessage());

        buttonProfileSettings.setOnClickListener(v -> {
            startActivity(new Intent(ChatActivity.this, ProfileSettingsActivity.class));
        });
    }

    private void loadUserProfileForToolbar() {
        profileRepository.getCurrentUserProfile(new ProfileRepository.SingleProfileCallback() {
            @Override
            public void onSuccess(Profile profile) {
                runOnUiThread(() -> {
                    if (profile.avatar_url != null && !profile.avatar_url.isEmpty()) {
                        Glide.with(ChatActivity.this).load(profile.avatar_url).circleCrop().into(buttonProfileSettings);
                    } else {
                        buttonProfileSettings.setImageResource(R.drawable.ic_default_avatar);
                    }
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading profile for toolbar: " + message);
                    buttonProfileSettings.setImageResource(R.drawable.ic_default_avatar);
                });
            }
        });
    }

    private void loadChatPartnerName() {
        chatRepository.getChatDetails(chatId, new ChatRepository.ChatDetailsCallback() {
            @Override
            public void onSuccess(Chat chat) {
                runOnUiThread(() -> {
                    String partnerName = "Chat"; // Default name
                    if (chat.chatMembers != null) {
                        for (ChatMember member : chat.chatMembers) {
                            if (member.profile != null && !member.profile.id.equals(currentUserId)) {
                                partnerName = member.profile.username;
                                break;
                            }
                        }
                    }
                    textViewToolbarTitle.setText(partnerName);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading chat partner name: " + message);
                    textViewToolbarTitle.setText("Error");
                });
            }
        });
    }

    private void loadMessages() {
        messagesApi.getMessages("eq." + chatId, "id,chat_id,sender_id:profiles(username),body,created_at")
                .enqueue(new Callback<List<Message>>() {
                    @Override
                    public void onResponse(Call<List<Message>> call, Response<List<Message>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            runOnUiThread(() -> {
                                messagesAdapter.setMessages(response.body());
                                recyclerViewMessages.scrollToPosition(messagesAdapter.getItemCount() - 1);
                            });
                        } else {
                            Log.e(TAG, "Failed to load messages: HTTP " + response.code());
                            Toast.makeText(ChatActivity.this, "Failed to load messages", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Message>> call, Throwable t) {
                        Log.e(TAG, "Error loading messages: " + t.getMessage(), t);
                        Toast.makeText(ChatActivity.this, "Error loading messages", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void sendMessage() {
        String messageContent = editTextMessage.getText().toString().trim();
        if (messageContent.isEmpty()) {
            Toast.makeText(this, "Message cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        MessagesApi.CreateMessageRequest request = new MessagesApi.CreateMessageRequest(
                chatId,
                currentUserId,
                messageContent
        );

        messagesApi.createMessage(request)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (response.isSuccessful()) {
                            runOnUiThread(() -> {
                                editTextMessage.setText("");
                                loadMessages();
                                Toast.makeText(ChatActivity.this, "Message sent!", Toast.LENGTH_SHORT).show();
                            });
                        }
                        else if (response.errorBody() != null) {
                            try {
                                String error = response.errorBody().string();
                                Log.e(TAG, "Failed to send message: HTTP " + response.code() + " " + error);
                                Toast.makeText(ChatActivity.this, "Failed to send message: " + error, Toast.LENGTH_LONG).show();
                            } catch (Exception e) {
                                Log.e(TAG, "Failed to send message: HTTP " + response.code() + " Error parsing error body: " + e.getMessage());
                                Toast.makeText(ChatActivity.this, "Failed to send message", Toast.LENGTH_SHORT).show();
                            }
                        }
                        else {
                            Log.e(TAG, "Failed to send message: HTTP " + response.code());
                            Toast.makeText(ChatActivity.this, "Failed to send message", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        Log.e(TAG, "Error sending message: " + t.getMessage(), t);
                        Toast.makeText(ChatActivity.this, "Error sending message", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}