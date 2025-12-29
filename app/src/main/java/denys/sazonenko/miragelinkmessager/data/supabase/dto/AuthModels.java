package denys.sazonenko.miragelinkmessager.data.supabase.dto;

import com.google.gson.annotations.SerializedName;

public class AuthModels {

    public static class SignUpRequest {
        public String email;
        public String password;
        public SignUpRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class LoginRequest {
        public String email;
        public String password;
        public LoginRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class AuthResponse {
        @SerializedName("access_token") public String accessToken;
        @SerializedName("refresh_token") public String refreshToken;
        @SerializedName("token_type") public String tokenType;
        @SerializedName("expires_in") public long expiresIn;
        public User user;

        public static class User {
            public String id;
            public String email;
        }
    }
}
