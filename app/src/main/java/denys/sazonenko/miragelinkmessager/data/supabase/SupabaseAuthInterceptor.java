package denys.sazonenko.miragelinkmessager.data.supabase;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class SupabaseAuthInterceptor implements Interceptor {
    private final String anonKey;
    private final TokenStorage tokenStorage;

    public SupabaseAuthInterceptor(String anonKey, TokenStorage tokenStorage) {
        this.anonKey = anonKey;
        this.tokenStorage = tokenStorage;
    }

    @NonNull
    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();

        Request.Builder b = original.newBuilder()
                .header("apikey", anonKey);

        String token = tokenStorage.getAccessToken();
        if (token != null && !token.isEmpty()) {
            b.header("Authorization", "Bearer " + token);
        }

        // Для PostgREST иногда полезно:
        b.header("Accept", "application/json");

        return chain.proceed(b.build());
    }
}
