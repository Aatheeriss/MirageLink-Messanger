package denys.sazonenko.miragelinkmessager.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.data.repo.ProfileRepository;
import denys.sazonenko.miragelinkmessager.data.supabase.SupabaseServiceFactory;
import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.ProfilesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.StorageApi;
import denys.sazonenko.miragelinkmessager.model.Profile;
import retrofit2.Retrofit;

public class ProfileSettingsActivity extends AppCompatActivity {

    private static final String TAG = "ProfileSettingsActivity";

    private ImageView imageViewAvatar;
    private Button buttonChangeAvatar;
    private EditText editTextUsername;
    private Button buttonSaveProfile;

    private Uri selectedImageUri;
    private ActivityResultLauncher<String> pickImageLauncher;

    private ProfileRepository profileRepository;
    private TokenStorage tokenStorage;
    private String currentUserId;
    private String accessToken;
    private String currentAvatarUrl; // To store the existing or newly uploaded avatar URL

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_settings);

        imageViewAvatar = findViewById(R.id.imageViewAvatar);
        buttonChangeAvatar = findViewById(R.id.buttonChangeAvatar);
        editTextUsername = findViewById(R.id.editTextUsername);
        buttonSaveProfile = findViewById(R.id.buttonSaveProfile);

        tokenStorage = new TokenStorage(this);
        currentUserId = tokenStorage.getUserId();
        accessToken = tokenStorage.getAccessToken();

        if (currentUserId == null || accessToken == null) {
            Toast.makeText(this, "User not logged in. Please re-login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        Retrofit retrofit = SupabaseServiceFactory.createRetrofit(tokenStorage);
        ProfilesApi profilesApi = retrofit.create(ProfilesApi.class);
        StorageApi storageApi = retrofit.create(StorageApi.class);
        profileRepository = new ProfileRepository(profilesApi, storageApi, currentUserId);

        // Initialize ActivityResultLauncher
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        Glide.with(this).load(uri).into(imageViewAvatar);
                    } else {
                        selectedImageUri = null;
                        // If selection is cancelled and there's no current avatar, show default
                        if (currentAvatarUrl == null || currentAvatarUrl.isEmpty()) {
                            imageViewAvatar.setImageResource(R.drawable.ic_default_avatar);
                        }
                    }
                }
        );

        buttonChangeAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        buttonSaveProfile.setOnClickListener(v -> saveProfile());

        loadUserProfile();
    }

    private void loadUserProfile() {
        buttonSaveProfile.setEnabled(false);
        profileRepository.getCurrentUserProfile(new ProfileRepository.SingleProfileCallback() {
            @Override
            public void onSuccess(Profile profile) {
                runOnUiThread(() -> {
                    editTextUsername.setText(profile.username);
                    currentAvatarUrl = profile.avatar_url; // Store current avatar URL
                    if (currentAvatarUrl != null && !currentAvatarUrl.isEmpty()) {
                        Glide.with(ProfileSettingsActivity.this).load(currentAvatarUrl).into(imageViewAvatar);
                    } else {
                        imageViewAvatar.setImageResource(R.drawable.ic_default_avatar);
                    }
                    buttonSaveProfile.setEnabled(true);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Error loading user profile: " + message);
                    Toast.makeText(ProfileSettingsActivity.this, "Failed to load profile: " + message, Toast.LENGTH_LONG).show();
                    buttonSaveProfile.setEnabled(true);
                });
            }
        });
    }

    private void saveProfile() {
        String newUsername = editTextUsername.getText().toString().trim();
        if (newUsername.isEmpty()) {
            Toast.makeText(this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        buttonSaveProfile.setEnabled(false);

        if (selectedImageUri != null) {
            // Upload new avatar first
            profileRepository.uploadAvatar(this, selectedImageUri, currentUserId, accessToken, new ProfileRepository.UploadCallback() {
                @Override
                public void onSuccess(String publicUrl) {
                    currentAvatarUrl = publicUrl; // Update current avatar URL to the new one
                    updateUserProfile(newUsername, currentAvatarUrl);
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        Log.e(TAG, "Avatar upload failed: " + message);
                        Toast.makeText(ProfileSettingsActivity.this, "Avatar upload failed: " + message, Toast.LENGTH_LONG).show();
                        buttonSaveProfile.setEnabled(true);
                    });
                }
            });
        } else {
            // No new avatar selected, update profile with existing avatar URL (or null if none)
            updateUserProfile(newUsername, currentAvatarUrl);
        }
    }

    private void updateUserProfile(String username, String avatarUrl) {
        profileRepository.updateProfile(currentUserId, username, avatarUrl, new ProfileRepository.UpdateProfileCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    Toast.makeText(ProfileSettingsActivity.this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();
                    finish(); // Close activity
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    Log.e(TAG, "Profile update failed: " + message);
                    Toast.makeText(ProfileSettingsActivity.this, "Profile update failed: " + message, Toast.LENGTH_LONG).show();
                    buttonSaveProfile.setEnabled(true);
                });
            }
        });
    }
}