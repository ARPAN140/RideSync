package com.ridesync.app.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.ridesync.app.R;
import com.ridesync.app.models.RidePost;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter for the matching view screen.
 * Shows users heading to the same destination with a WhatsApp message button.
 */
public class MatchingAdapter extends RecyclerView.Adapter<MatchingAdapter.ViewHolder> {

    private List<RidePost> posts = new ArrayList<>();
    private final String destination;

    public MatchingAdapter(String destination) {
        this.destination = destination;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_matching_user, parent, false);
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
     * Update with new matching posts.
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
        private final TextView tvAvatar;
        private final TextView tvName;
        private final TextView tvTime;
        private final TextView tvSeats;
        private final MaterialButton btnMessage;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tv_match_avatar);
            tvName = itemView.findViewById(R.id.tv_match_name);
            tvTime = itemView.findViewById(R.id.tv_match_time);
            tvSeats = itemView.findViewById(R.id.tv_match_seats);
            btnMessage = itemView.findViewById(R.id.btn_message);
        }

        void bind(RidePost post) {
            tvName.setText(post.getUserName());
            tvTime.setText(post.getRelativeTime());

            // Display vacant seats
            int seats = post.getVacantSeats();
            if (seats <= 0) seats = 1; // fallback for old posts
            tvSeats.setText(seats == 1
                    ? itemView.getContext().getString(R.string.one_seat_available)
                    : itemView.getContext().getString(R.string.seats_available, seats));

            // Generate initials
            String name = post.getUserName();
            if (name != null && !name.isEmpty()) {
                String[] parts = name.trim().split("\\s+");
                String initials;
                if (parts.length >= 2) {
                    initials = ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
                } else {
                    initials = ("" + parts[0].charAt(0)).toUpperCase();
                }
                tvAvatar.setText(initials);
            } else {
                tvAvatar.setText("?");
            }

            // WhatsApp Message button
            btnMessage.setOnClickListener(v -> {
                openWhatsApp(v.getContext(), post.getUserPhone(), post.getDestination());
            });
        }

        /**
         * Opens WhatsApp chat with the user's phone number and a pre-filled message.
         */
        private void openWhatsApp(Context context, String phone, String dest) {
            try {
                // Clean phone number (remove spaces, dashes, etc.)
                String cleanPhone = phone != null ? phone.replaceAll("[^0-9+]", "") : "";
                if (cleanPhone.startsWith("+")) {
                    cleanPhone = cleanPhone.substring(1);
                }

                String message = context.getString(R.string.whatsapp_message, dest);
                String encodedMessage = URLEncoder.encode(message, "UTF-8");

                String url = "https://wa.me/" + cleanPhone + "?text=" + encodedMessage;
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));

                if (intent.resolveActivity(context.getPackageManager()) != null) {
                    context.startActivity(intent);
                } else {
                    // Try direct intent if wa.me doesn't resolve
                    Intent waIntent = new Intent(Intent.ACTION_VIEW);
                    waIntent.setData(Uri.parse(url));
                    context.startActivity(waIntent);
                }
            } catch (Exception e) {
                Toast.makeText(context, R.string.whatsapp_not_installed,
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}
