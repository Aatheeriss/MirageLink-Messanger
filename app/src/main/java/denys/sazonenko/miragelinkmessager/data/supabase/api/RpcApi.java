package denys.sazonenko.miragelinkmessager.data.supabase.api;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;

public interface RpcApi {

    // Request body for creating a direct chat
    class CreateDirectChatRequest {
        public String other_user_id;

        public CreateDirectChatRequest(String other_user_id) {
            this.other_user_id = other_user_id;
        }
    }

    @Headers("Content-Type: application/json")
    @POST("rest/v1/rpc/create_direct_chat")
    Call<String> createDirectChat(@Body CreateDirectChatRequest request);
}