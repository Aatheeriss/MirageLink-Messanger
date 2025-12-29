package denys.sazonenko.miragelinkmessager.data.supabase;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStorage {
    private static final String PREFS = "auth_prefs";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_CODE_VERIFIER = "pkce_code_verifier";

    private final SharedPreferences sp;

    public TokenStorage(Context ctx) {
        sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveTokens(String accessToken, String refreshToken, String userId) {
        sp.edit()
                .putString(KEY_ACCESS, accessToken)
                .putString(KEY_REFRESH, refreshToken)
                .putString(KEY_USER_ID, userId)
                .apply();
    }

    public void saveCodeVerifier(String codeVerifier) {
        sp.edit().putString(KEY_CODE_VERIFIER, codeVerifier).apply();
    }

    public String getCodeVerifier() {
        return sp.getString(KEY_CODE_VERIFIER, null);
    }

    public void clearCodeVerifier() {
        sp.edit().remove(KEY_CODE_VERIFIER).apply();
    }

    public String getAccessToken() { return sp.getString(KEY_ACCESS, null); }
    public String getRefreshToken() { return sp.getString(KEY_REFRESH, null); }
    public String getUserId() { return sp.getString(KEY_USER_ID, null); }

    public void clear() {
        sp.edit().clear().apply();
    }
}