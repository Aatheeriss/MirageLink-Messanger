package denys.sazonenko.miragelinkmessager.data.repo;

import android.util.Log;

import java.util.HashMap;
import java.util.Map;

import denys.sazonenko.miragelinkmessager.data.supabase.TokenStorage;
import denys.sazonenko.miragelinkmessager.data.supabase.api.AuthApi;
import denys.sazonenko.miragelinkmessager.data.supabase.dto.AuthModels;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {
    private static final String TAG = "AuthRepository";

    private final AuthApi authApi;
    private final TokenStorage tokenStorage;

    public interface CallbackResult {
        void onSuccess(String userId);
        void onError(String message);
    }

    public AuthRepository(AuthApi authApi, TokenStorage tokenStorage) {
        this.authApi = authApi;
        this.tokenStorage = tokenStorage;
    }

    public void register(String email, String password, CallbackResult cb) {
        authApi.signUp(new AuthModels.SignUpRequest(email, password))
                .enqueue(new Callback<AuthModels.AuthResponse>() {
                    @Override public void onResponse(Call<AuthModels.AuthResponse> call, Response<AuthModels.AuthResponse> r) {
                        if (!r.isSuccessful() || r.body() == null) {
                            cb.onError("Sign up failed: HTTP " + r.code());
                            return;
                        }
                        AuthModels.AuthResponse body = r.body();
                        String userId = (body.user != null) ? body.user.id : null;
                        if (body.accessToken != null && userId != null) {
                            tokenStorage.saveTokens(body.accessToken, body.refreshToken, userId);
                        }
                        cb.onSuccess(userId);
                    }
                    @Override public void onFailure(Call<AuthModels.AuthResponse> call, Throwable t) {
                        cb.onError(t.getMessage());
                    }
                });
    }

    public void login(String email, String password, CallbackResult cb) {
        authApi.login("password", new AuthModels.LoginRequest(email, password))
                .enqueue(new Callback<AuthModels.AuthResponse>() {
                    @Override public void onResponse(Call<AuthModels.AuthResponse> call, Response<AuthModels.AuthResponse> r) {
                        if (!r.isSuccessful() || r.body() == null) {
                            cb.onError("Login failed: HTTP " + r.code());
                            return;
                        }
                        AuthModels.AuthResponse body = r.body();
                        String userId = (body.user != null) ? body.user.id : null;
                        if (userId != null) {
                            tokenStorage.saveTokens(body.accessToken, body.refreshToken, userId);
                        }
                        cb.onSuccess(userId);
                    }
                    @Override public void onFailure(Call<AuthModels.AuthResponse> call, Throwable t) {
                        cb.onError(t.getMessage());
                    }
                });
    }

    public void exchangePkceCode(String authCode, String codeVerifier, String redirectUri, CallbackResult cb) {
        Map<String, String> body = new HashMap<>();
        body.put("auth_code", authCode);
        body.put("code_verifier", codeVerifier);
        body.put("redirect_uri", redirectUri);

        authApi.exchangeCode("pkce", body)
                .enqueue(new Callback<AuthModels.AuthResponse>() {
                    @Override
                    public void onResponse(Call<AuthModels.AuthResponse> call, Response<AuthModels.AuthResponse> r) {
                        if (!r.isSuccessful() || r.body() == null) {
                            String errorBody = "";
                            try {
                                if (r.errorBody() != null) {
                                    errorBody = r.errorBody().string();
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing error body: " + e.getMessage());
                            }
                            cb.onError("PKCE exchange failed: HTTP " + r.code() + " - " + errorBody);
                            return;
                        }

                        AuthModels.AuthResponse body = r.body();
                        String userId = (body.user != null) ? body.user.id : null;
                        if (body.accessToken != null && userId != null) {
                            tokenStorage.saveTokens(body.accessToken, body.refreshToken, userId);
                            tokenStorage.clearCodeVerifier(); // Clear verifier after successful exchange
                            cb.onSuccess(userId);
                        } else {
                            cb.onError("PKCE exchange failed: Missing tokens or user ID in response.");
                        }
                    }

                    @Override
                    public void onFailure(Call<AuthModels.AuthResponse> call, Throwable t) {
                        Log.e(TAG, "PKCE exchange error: " + t.getMessage(), t);
                        cb.onError("PKCE exchange error: " + t.getMessage());
                    }
                });
    }

    public void logout() {
        tokenStorage.clear();
    }
}