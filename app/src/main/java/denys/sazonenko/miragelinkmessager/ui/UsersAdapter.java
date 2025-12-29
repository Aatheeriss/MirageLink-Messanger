package denys.sazonenko.miragelinkmessager.ui;

import android.util.Log; // Import Log
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import denys.sazonenko.miragelinkmessager.R;
import denys.sazonenko.miragelinkmessager.model.Profile;

public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.UserViewHolder> {

    private static final String TAG = "UsersAdapter"; // Add TAG
    private List<Profile> users = new ArrayList<>();
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Profile user);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
        Log.d(TAG, "OnItemClickListener set.");
    }

    public void setUsers(List<Profile> users) {
        this.users = users;
        Log.d(TAG, "Users set. Count: " + users.size());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        Profile currentUser = users.get(position);
        Log.d(TAG, "Binding view holder for user: " + currentUser.username);

        holder.textViewUsername.setText(currentUser.username);

        holder.itemView.setOnClickListener(v -> {
            Log.d(TAG, "Item clicked: " + currentUser.username);
            if (listener != null) {
                Log.d(TAG, "Listener is not null. Calling onItemClick.");
                listener.onItemClick(currentUser);
            } else {
                Log.e(TAG, "Listener is null. Cannot handle click.");
            }
        });
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView textViewUsername;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewUsername = itemView.findViewById(R.id.textViewUsername);
        }
    }
}