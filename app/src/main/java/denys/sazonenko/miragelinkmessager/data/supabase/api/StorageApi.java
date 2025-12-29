package denys.sazonenko.miragelinkmessager.data.supabase.api;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part; // Added import for @Part
import retrofit2.http.Path;

public interface StorageApi {

    String BUCKET_NAME = "avatars"; // Your Supabase Storage bucket name

    @Multipart
    @POST("storage/v1/object/avatars/{path}")
    Call<ResponseBody> uploadAvatar(
            @Path("path") String path,
            @Header("Authorization") String authorization,
            @Header("x-upsert") String xUpsert, // For overwriting existing files
            @Part MultipartBody.Part file // Corrected annotation from @MultipartBody.Part to @Part
    );

    @GET("storage/v1/object/public/avatars/{path}")
    Call<ResponseBody> downloadAvatar(
            @Path("path") String path
    );

    // Method to get a public URL for a file
    @POST("storage/v1/object/sign/avatars/{path}")
    @Headers("Content-Type: application/json")
    Call<GetPublicUrlResponse> getPublicUrl(
            @Path("path") String path,
            @Body GetPublicUrlRequest request // Usually an empty body or { "expiresIn": 3600 }
    );

    class GetPublicUrlRequest {
        // This class might be empty or contain fields like 'expiresIn'
        // For public URLs, often no specific request body is needed beyond the path
    }

    class GetPublicUrlResponse {
        public String signedURL;
    }
}