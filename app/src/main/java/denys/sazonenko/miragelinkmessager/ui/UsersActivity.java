package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.stream.Collectors;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.ChatRepository;
import denys.sazonenko.miragelinkmessager.data.repo.ProfileRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ChatsApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ProfilesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.RpcApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.StorageApi;
import denys.sazonenko.miragelinkmessager.model.Profile;
import retrofit2.Retrofit;

public class UsersActivity extends AppCompatActivity {

    private static final String TAG = "UsersActivity";
    public static final String EXTRA_CHAT_ID = "extra_chat_id";

    private RecyclerView recyclerViewUsers;
    private UsersAdapter usersAdapter;
    private ProfileRepository profileRepository;
    private ChatRepository chatRepository;
    private String currentUserId;

    private ImageView buttonProfileSettings;
    private EditText editTextSearchChat;
    private TextView textViewToolbarTitle; // New field for toolbar title

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_users);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        buttonProfileSettings = findViewById(R.id.buttonProfileSettings);
        editTextSearchChat = findViewById(R.id.editTextSearchChat);
        textViewToolbarTitle = findViewById(R.id.textViewToolbarTitle); // Find the new TextView

        // Configure toolbar elements for UsersActivity
        editTextSearchChat.setVisibility(View.VISIBLE);
        textViewToolbarTitle.setVisibility(View.GONE);

        recyclerViewUsers = findViewById(R.id.recyclerViewUsers);
        recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));

        usersAdapter = new UsersAdapter();
        recyclerViewUsers.setAdapter(usersAdapter);

        TokenStorage tokenStorage = new TokenStorage(this);
        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);

        ProfilesApi profilesApi = retrofit.create(ProfilesApi.class);
        StorageApi storageApi = retrofit.create(StorageApi.class); // Initialize StorageApi
        ChatsApi chatsApi = retrofit.create(ChatsApi.class); // Initialize ChatsApi
        
        currentUserId = tokenStorage.getUserId(); // Retrieve current user ID
        if (currentUserId == null) {
            Log.e(TAG, "Current user ID is null. Cannot initialize repositories.");
            Toast.makeText(this, "User not logged in correctly. Please re-login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, LoginActivity.class)); // Redirect to login
            finish();
            return;
        }
        profileRepository = new ProfileRepository(profilesApi, storageApi, currentUserId); // Pass StorageApi and userId

        RpcApi rpcApi = retrofit.create(RpcApi.class);
        chatRepository = new ChatRepository(rpcApi, chatsApi, currentUserId); // Pass ChatsApi to ChatRepository

        loadUsers();
        loadUserProfileForToolbar();

        buttonProfileSettings.setOnClickListener(v -> {
            startActivity(new Intent(UsersActivity.this, ProfileSettingsActivity.class));
        });

        usersAdapter.setOnItemClickListener(user -> {
            Log.d(TAG, "User clicked: " + user.username + " (ID: " + user.id + ")");
            if (currentUserId != null && !currentUserId.equals(user.id)) {
                Log.d(TAG, "Calling createChatAndOpenChatActivity for targetUserId: " + user.id);
                createChatAndOpenChatActivity(user.id);
            } else {
                Toast.makeText(UsersActivity.this, "Cannot chat with yourself", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Cannot chat with self: " + user.id);
            }
        });

        // TODO: Implement search chat logic for editTextSearchChat
    }

    private void loadUsers() {
        profileRepository.getProfiles(new ProfileRepository.ProfileListCallback() { // Changed to ProfileListCallback
            @Override
            public void onSuccess(List<Profile> data) {
                runOnUiThread(() -> {
                    // Filter out the current user from the list
                    List<Profile> filteredUsers = data.stream()
                            .filter(profile -> !profile.id.equals(currentUserId))
                            .collect(Collectors.toList());
                    usersAdapter.setUsers(filteredUsers);
                    // Toast.makeText(UsersActivity.this, "Users loaded successfully", Toast.LENGTH_SHORT).show(); // Removed for cleaner UI
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading users: " + message);
                    Toast.makeText(UsersActivity.this, "Error loading users: " + message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void loadUserProfileForToolbar() {
        profileRepository.getCurrentUserProfile(new ProfileRepository.SingleProfileCallback() {
            @Override
            public void onSuccess(Profile profile) {
                runOnUiThread(() -> {
                    if (profile.avatar_url != null && !profile.avatar_url.isEmpty()) {
                        Glide.with(UsersActivity.this).load(profile.avatar_url).circleCrop().into(buttonProfileSettings);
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

    private void createChatAndOpenChatActivity(String targetUserId) {
        chatRepository.createDirectChat(targetUserId, new ChatRepository.ChatCreationCallback() {
            @Override
            public void onSuccess(String chatId) {
                runOnUiThread(() -> {
                    Log.d(TAG, "Chat creation successful. Chat ID: " + chatId);
                    Toast.makeText(UsersActivity.this, "Chat created: " + chatId, Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(UsersActivity.this, ChatActivity.class);
                    intent.putExtra(EXTRA_CHAT_ID, chatId);
                    startActivity(intent);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error creating chat: " + message);
                    Toast.makeText(UsersActivity.this, "Error creating chat: " + message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}