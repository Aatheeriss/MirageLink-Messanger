package denys.sazonenko.miragelinkmessager.data.supabase.api;

import denys.sazonenko.miragelinkmessager.data.supabase.dto.AuthModels;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

import java.util.Map;

public interface AuthApi {

    @Headers({
            "Content-Type: application/json"
    })
    @POST("auth/v1/signup")
    Call<AuthModels.AuthResponse> signUp(@Body AuthModels.SignUpRequest body);

    @Headers({
            "Content-Type: application/json"
    })
    @POST("auth/v1/token")
    Call<AuthModels.AuthResponse> login(
            @Query("grant_type") String grantType, // "password"
            @Body AuthModels.LoginRequest body
    );

    @Headers({
            "Content-Type: application/json"
    })
    @POST("auth/v1/token")
    Call<AuthModels.AuthResponse> exchangeCode(
            @Query("grant_type") String grantType,
            @Body Map<String, String> body
    );
}
