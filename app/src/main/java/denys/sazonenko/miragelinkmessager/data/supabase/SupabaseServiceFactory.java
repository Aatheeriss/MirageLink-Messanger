package denys.sazonenko.miragelinkmessager.data.supabase;

import denys.sazonenko.miragelinkmessager.BuildConfig;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SupabaseServiceFactory {

    public static Retrofit createRetrofit(TokenStorage tokenStorage) {
        HttpLoggingInterceptor log = new HttpLoggingInterceptor();
        log.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new SupabaseAuthInterceptor(BuildConfig.SUPABASE_ANON_KEY, tokenStorage))
                .addInterceptor(log)
                .build();
        String url = BuildConfig.SUPABASE_URL;

        if (url == null || url.trim().isEmpty()) {
            throw new IllegalStateException("SUPABASE_URL is empty. Check local.properties + build.gradle buildConfigField.");
        }
        if (!url.startsWith("http")) {
            throw new IllegalStateException("SUPABASE_URL must start with https:// : " + url);
        }

        return new Retrofit.Builder()
                .baseUrl(BuildConfig.SUPABASE_URL + "/")
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();
    }
}
