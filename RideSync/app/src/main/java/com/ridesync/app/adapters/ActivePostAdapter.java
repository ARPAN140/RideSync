package com.ridesync.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ridesync.app.R;
import com.ridesync.app.models.RidePost;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for displaying active ride posts on the home screen.
 * Shows user avatar initials, name, destination, and relative time.
 */
public class ActivePostAdapter extends RecyclerView.Adapter<ActivePostAdapter.ViewHolder> {

    private List<RidePost> posts = new ArrayList<>();
    private OnPostClickListener listener;

    public interface OnPostClickListener {
        void onPostClick(RidePost post);
    }

    public ActivePostAdapter(OnPostClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_active_post, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RidePost post = posts.get(position);
        holder.bind(post);
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    /**
     * Update the adapter's data set with new posts.
     * Filters out expired posts client-side for extra safety.
     */
    public void updatePosts(List<RidePost> newPosts) {
        this.posts.clear();
        for (RidePost post : newPosts) {
            if (post.isActive()) {
                this.posts.add(post);
            }
        }
        notifyDataSetChanged();
    }

    public int getActiveCount() {
        return posts.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvInitials;
        private final TextView tvUserName;
        private final TextView tvDestination;
        private final TextView tvTime;
        private final TextView tvSeats;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitials = itemView.findViewById(R.id.tv_avatar_initials);
            tvUserName = itemView.findViewById(R.id.tv_post_user_name);
            tvDestination = itemView.findViewById(R.id.tv_post_destination);
            tvTime = itemView.findViewById(R.id.tv_post_time);
            tvSeats = itemView.findViewById(R.id.tv_post_seats);
        }

        void bind(RidePost post) {
            tvUserName.setText(post.getUserName());
            tvDestination.setText(post.getDestination());
            tvTime.setText(post.getRelativeTime());

            // Display vacant seats
            int seats = post.getVacantSeats();
            if (seats <= 0) seats = 1; // fallback for old posts
            tvSeats.setText(seats == 1
                    ? itemView.getContext().getString(R.string.one_seat_available)
                    : itemView.getContext().getString(R.string.seats_available, seats));

            // Generate initials from name
            String name = post.getUserName();
            if (name != null && !name.isEmpty()) {
                String[] parts = name.trim().split("\\s+");
                String initials;
                if (parts.length >= 2) {
                    initials = ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
                } else {
                    initials = ("" + parts[0].charAt(0)).toUpperCase();
                }
                tvInitials.setText(initials);
            } else {
                tvInitials.setText("?");
            }

            // Click to navigate to matching view for this destination
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPostClick(post);
                }
            });
        }
    }
}
