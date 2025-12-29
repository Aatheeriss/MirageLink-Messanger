package denys.sazonenko.miragelinkmessager.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.model.Message;

public class MessagesAdapter extends RecyclerView.Adapter<MessagesAdapter.MessageViewHolder> {

    private List<Message> messages = new ArrayList<>();
    private String currentUserId;

    public MessagesAdapter(String currentUserId) {
        this.currentUserId = currentUserId;
    }

    public void setMessages(List<Message> messages) {
        this.messages = messages;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message currentMessage = messages.get(position);

        String senderName;
        if (currentMessage.sender != null) {
            if (currentMessage.sender.id != null && currentMessage.sender.id.equals(currentUserId)) {
                senderName = "You";
            } else if (currentMessage.sender.username != null) {
                senderName = currentMessage.sender.username; // Use the fetched username
            } else {
                senderName = "Unknown Profile"; // Fallback if username is null
            }
        } else {
            senderName = "Unknown Sender"; // Fallback if sender Profile object is null
        }

        holder.textViewSender.setText(senderName);
        holder.textViewMessageContent.setText(currentMessage.body);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView textViewSender;
        TextView textViewMessageContent;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewSender = itemView.findViewById(R.id.textViewSender);
            textViewMessageContent = itemView.findViewById(R.id.textViewMessageContent);
        }
    }
}