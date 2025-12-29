package denys.sazonenko.miragelinkmessager.data.repo;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

import denys.sazonenko.miragelinkmessager.data.supabase.api.ProfilesApi;
import denys.sazonenko.miragelinkmessager.data.supabase.api.StorageApi;
import denys.sazonenko.miragelinkmessager.model.Profile;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileRepository {
    private static final String TAG = "ProfileRepository";

    private final ProfilesApi profilesApi;
    private final StorageApi storageApi;
    private final String currentUserId;

    public interface ProfileListCallback {
        void onSuccess(List<Profile> data);
        void onError(String message);
    }

    public interface SingleProfileCallback {
        void onSuccess(Profile profile);
        void onError(String message);
    }

    public interface UploadCallback {
        void onSuccess(String publicUrl);
        void onError(String message);
    }

    public interface UpdateProfileCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface UsernameCheckCallback {
        void onResult(boolean exists);
        void onError(String message);
    }

    public ProfileRepository(ProfilesApi profilesApi, StorageApi storageApi, String currentUserId) {
        this.profilesApi = profilesApi;
        this.storageApi = storageApi;
        this.currentUserId = currentUserId;
    }

    public void getProfiles(ProfileListCallback cb) {
        profilesApi.listProfiles("id,username", 100) // Fetch up to 100 profiles
                .enqueue(new Callback<List<Profile>>() {
                    @Override
                    public void onResponse(Call<List<Profile>> call, Response<List<Profile>> r) {
                        if (!r.isSuccessful() || r.body() == null) {
                            cb.onError("Failed to load profiles: HTTP " + r.code());
                            return;
                        }
                        cb.onSuccess(r.body());
                    }

                    @Override
                    public void onFailure(Call<List<Profile>> call, Throwable t) {
                        cb.onError(t.getMessage());
                    }
                });
    }

    public void getCurrentUserProfile(SingleProfileCallback cb) {
        if (currentUserId == null || currentUserId.isEmpty()) {
            cb.onError("Current user ID is not available.");
            return;
        }

        profilesApi.getProfile("eq." + currentUserId, "id,username,avatar_url")
                .enqueue(new Callback<List<Profile>>() {
                    @Override
                    public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                            cb.onSuccess(response.body().get(0)); // Expecting a single profile
                        } else {
                            Log.e(TAG, "Failed to load current user profile: HTTP " + response.code());
                            cb.onError("Failed to load profile: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Profile>> call, Throwable t) {
                        Log.e(TAG, "Error loading current user profile: " + t.getMessage(), t);
                        cb.onError(t.getMessage());
                    }
                });
    }

    public void uploadAvatar(Context context, Uri imageUri, String userId, String accessToken, UploadCallback cb) {
        String fileName = userId + ".jpg"; // Simple filename based on user ID
        File file = null;
        InputStream inputStream = null;
        FileOutputStream outputStream = null;

        try {
            inputStream = context.getContentResolver().openInputStream(imageUri);
            if (inputStream == null) {
                cb.onError("Could not open image stream.");
                return;
            }

            file = new File(context.getCacheDir(), fileName);
            outputStream = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            outputStream.flush();

            RequestBody requestBody = RequestBody.create(file, MediaType.parse(context.getContentResolver().getType(imageUri)));
            MultipartBody.Part filePart = MultipartBody.Part.createFormData("file", file.getName(), requestBody);

            String authorizationHeader = "Bearer " + accessToken;

            storageApi.uploadAvatar(fileName, authorizationHeader, "true", filePart)
                    .enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                            if (response.isSuccessful()) {
                                // Get public URL for the uploaded avatar
                                storageApi.getPublicUrl(fileName, new StorageApi.GetPublicUrlRequest())
                                        .enqueue(new Callback<StorageApi.GetPublicUrlResponse>() {
                                            @Override
                                            public void onResponse(Call<StorageApi.GetPublicUrlResponse> call, Response<StorageApi.GetPublicUrlResponse> urlResponse) {
                                                if (urlResponse.isSuccessful() && urlResponse.body() != null) {
                                                    cb.onSuccess(urlResponse.body().signedURL);
                                                } else {
                                                    Log.e(TAG, "Failed to get public URL: HTTP " + urlResponse.code());
                                                    cb.onError("Uploaded but failed to get public URL.");
                                                }
                                            }

                                            @Override
                                            public void onFailure(Call<StorageApi.GetPublicUrlResponse> call, Throwable t) {
                                                Log.e(TAG, "Error getting public URL: " + t.getMessage(), t);
                                                cb.onError("Error getting public URL: " + t.getMessage());
                                            }
                                        });
                            } else {
                                String errorBody = "";
                                try {
                                    if (response.errorBody() != null) {
                                        errorBody = response.errorBody().string();
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error parsing error body: " + e.getMessage());
                                }
                                Log.e(TAG, "Failed to upload avatar: HTTP " + response.code() + " " + errorBody);
                                cb.onError("Failed to upload avatar: HTTP " + response.code() + " - " + errorBody);
                            }
                        }

                        @Override
                        public void onFailure(Call<ResponseBody> call, Throwable t) {
                            Log.e(TAG, "Error uploading avatar: " + t.getMessage(), t);
                            cb.onError("Error uploading avatar: " + t.getMessage());
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error processing image for upload: " + e.getMessage(), e);
            cb.onError("Error processing image for upload: " + e.getMessage());
        } finally {
            try {
                if (inputStream != null) inputStream.close();
                if (outputStream != null) outputStream.close();
                if (file != null) file.delete();
            } catch (Exception e) {
                Log.e(TAG, "Error closing streams or deleting temp file: " + e.getMessage(), e);
            }
        }
    }

    public void updateProfile(String userId, String username, String avatarUrl, UpdateProfileCallback cb) {
        ProfilesApi.UpdateProfileRequest request = new ProfilesApi.UpdateProfileRequest(username, avatarUrl);

        profilesApi.updateProfile("eq." + userId, request)
                .enqueue(new Callback<List<Profile>>() {
                    @Override
                    public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                        if (response.isSuccessful()) {
                            cb.onSuccess();
                        } else {
                            String errorBody = "";
                            try {
                                if (response.errorBody() != null) {
                                    errorBody = response.errorBody().string();
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing error body: " + e.getMessage());
                            }
                            Log.e(TAG, "Failed to update profile: HTTP " + response.code() + " " + errorBody);
                            cb.onError("Failed to update profile: HTTP " + response.code() + " - " + errorBody);
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Profile>> call, Throwable t) {
                        Log.e(TAG, "Error updating profile: " + t.getMessage(), t);
                        cb.onError("Error updating profile: " + t.getMessage());
                    }
                });
    }

    public void checkUsernameAvailability(String username, UsernameCheckCallback cb) {
        profilesApi.checkUsernameExists("eq." + username, "id")
                .enqueue(new Callback<List<Profile>>() {
                    @Override
                    public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            boolean exists = !response.body().isEmpty();
                            cb.onResult(exists);
                        } else {
                            Log.e(TAG, "Failed to check username availability: HTTP " + response.code());
                            cb.onError("Failed to check username availability: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Profile>> call, Throwable t) {
                        Log.e(TAG, "Error checking username availability: " + t.getMessage(), t);
                        cb.onError(t.getMessage());
                    }
                });
    }
}