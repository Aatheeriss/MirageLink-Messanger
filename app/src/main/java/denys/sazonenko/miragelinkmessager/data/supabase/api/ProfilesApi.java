package denys.sazonenko.miragelinkmessager.data.supabase.api;

import java.util.List;

import denys.sazonenko.miragelinkmessager.model.Profile;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.Body;
import retrofit2.http.Query;

public interface ProfilesApi {

    @GET("rest/v1/profiles")
    Call<List<Profile>> listProfiles(
            @Query("select") String select,
            @Query("limit") int limit
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> getProfile(
            @Query("id") String profileIdFilter,
            @Query("select") String select
    );

    @GET("rest/v1/profiles")
    Call<List<Profile>> checkUsernameExists(
            @Query("username") String usernameFilter,
            @Query("select") String select
    );

    class UpdateProfileRequest {
        public String username;
        public String avatar_url;

        public UpdateProfileRequest(String username, String avatarUrl) {
            this.username = username;
            this.avatar_url = avatarUrl;
        }
    }

    @Headers("Content-Type: application/json")
    @PATCH("rest/v1/profiles")
    Call<List<Profile>> updateProfile(
            @Query("id") String profileIdFilter,
            @Body UpdateProfileRequest request
    );
}