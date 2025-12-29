package denys.sazonenko.miragelinkmessager.data.supabase;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStorage {
    private static final String PREFS = "auth_prefs";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";

    private final SharedPreferences sp;

    public TokenStorage(Context ctx) {
        sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveTokens(String accessToken, String refreshToken) {
        sp.edit()
                .putString(KEY_ACCESS, accessToken)
                .putString(KEY_REFRESH, refreshToken)
                .apply();
    }

    public String getAccessToken() { return sp.getString(KEY_ACCESS, null); }
    public String getRefreshToken() { return sp.getString(KEY_REFRESH, null); }

    public void clear() {
        sp.edit().clear().apply();
    }
}