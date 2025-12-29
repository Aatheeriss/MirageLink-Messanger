package denys.sazonenko.miragelinkmessager.data.supabase.api;

import java.util.List;

import denys.sazonenko.miragelinkmessager.model.Message;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface MessagesApi {

    @GET("rest/v1/messages")
    Call<List<Message>> getMessages(
            @Query("chat_id") String chatIdFilter, // Changed annotation and parameter name
            @Query("select") String select
    );

    class CreateMessageRequest {
        public String chat_id;
        public String sender_id;
        public String body;

        public CreateMessageRequest(String chatId, String senderId, String body) {
            this.chat_id = chatId;
            this.sender_id = senderId;
            this.body = body;
        }
    }

    @Headers("Content-Type: application/json")
    @POST("rest/v1/messages")
    Call<Void> createMessage(@Body CreateMessageRequest request);
}