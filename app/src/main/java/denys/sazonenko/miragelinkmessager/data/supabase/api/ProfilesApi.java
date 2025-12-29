package denys.sazonenko.miragelinkmessager.data.supabase.api;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ProfilesApi {

    @GET("rest/v1/profiles")
    Call<List<Map<String, Object>>> listProfiles(
            @Query("select") String select,
            @Query("limit") int limit
    );
}