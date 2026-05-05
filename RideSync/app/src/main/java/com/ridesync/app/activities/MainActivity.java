package com.ridesync.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import com.ridesync.app.R;
import com.ridesync.app.adapters.ActivePostAdapter;
import com.ridesync.app.models.RidePost;
import com.ridesync.app.utils.CustomDestinationDialog;
import com.ridesync.app.utils.FirebaseHelper;
import com.ridesync.app.utils.RidePostManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main screen of RideSync.
 * Displays destination buttons (OBS, BOT, Metro, Custom) with live counts,
 * and a real-time feed of all active ride posts.
 */
public class MainActivity extends AppCompatActivity implements ActivePostAdapter.OnPostClickListener {

    private static final String TAG = "MainActivity";

    // Views
    private TextView tvUserName, tvActiveCount;
    private TextView badgeObs, badgeBot, badgeJiit;
    private RecyclerView rvActivePosts;
    private LinearLayout layoutEmptyState;
    private SwipeRefreshLayout swipeRefresh;
    private com.google.android.material.button.MaterialButton btnCancelPost;
    private ImageButton btnLogout;

    // Data
    private ActivePostAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private RidePostManager ridePostManager;
    private ListenerRegistration postsListener;

    // User info (cached from Firestore)
    private String currentUserName = "Student";
    private String currentUserPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseHelper = FirebaseHelper.getInstance();
        ridePostManager = new RidePostManager();

        // Check auth BEFORE setting content view
        if (!firebaseHelper.isLoggedIn()) {
            navigateToLogin();
            return;
        }

        setContentView(R.layout.activity_main);

        try {
            initViews();
            setupRecyclerView();
            setupListeners();
            loadUserProfile();
            startRealtimeUpdates();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing MainActivity", e);
            Toast.makeText(this, "Error loading home screen", Toast.LENGTH_LONG).show();
        }
    }

    private void initViews() {
        tvUserName = findViewById(R.id.tv_user_name);
        tvActiveCount = findViewById(R.id.tv_active_count);
        badgeObs = findViewById(R.id.badge_obs);
        badgeBot = findViewById(R.id.badge_bot);
        badgeJiit = findViewById(R.id.badge_jiit);
        rvActivePosts = findViewById(R.id.rv_active_posts);
        layoutEmptyState = findViewById(R.id.layout_empty_state);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        btnCancelPost = findViewById(R.id.btn_cancel_post);
        btnLogout = findViewById(R.id.btn_logout);
    }

    private void setupRecyclerView() {
        adapter = new ActivePostAdapter(this);
        rvActivePosts.setLayoutManager(new LinearLayoutManager(this));
        rvActivePosts.setAdapter(adapter);
    }

    private void setupListeners() {
        // Destination buttons — one-tap post creation
        findViewById(R.id.card_obs).setOnClickListener(v -> handleDestinationTap("OBS"));
        findViewById(R.id.card_bot).setOnClickListener(v -> handleDestinationTap("BOT"));
        findViewById(R.id.card_jiit).setOnClickListener(v -> handleDestinationTap("JIIT 62"));
        findViewById(R.id.card_custom).setOnClickListener(v -> showCustomDestinationDialog());

        // Cancel post
        btnCancelPost.setOnClickListener(v -> cancelMyPost());

        // Logout
        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.logout))
                    .setMessage("Are you sure you want to sign out?")
                    .setPositiveButton("Sign Out", (d, w) -> {
                        firebaseHelper.signOut();
                        navigateToLogin();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // Pull to refresh
        swipeRefresh.setColorSchemeResources(R.color.primary, R.color.secondary);
        swipeRefresh.setOnRefreshListener(() -> {
            swipeRefresh.setRefreshing(false);
        });
    }

    /**
     * Load user profile from Firestore to get name and phone.
     */
    private void loadUserProfile() {
        String userId = firebaseHelper.getCurrentUserId();
        if (userId == null) return;

        firebaseHelper.getUserDocument(userId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        currentUserName = doc.getString("name");
                        currentUserPhone = doc.getString("phone");
                        if (tvUserName != null) {
                            tvUserName.setText(currentUserName != null ? currentUserName : "Student");
                        }
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error loading profile", e));
    }

    /**
     * Start real-time Firestore listener for all active posts.
     * Uses a simple query that works WITHOUT composite indexes as a fallback.
     */
    private void startRealtimeUpdates() {
        try {
            // Simple query that doesn't require composite indexes
            postsListener = firebaseHelper.getRidePostsCollection()
                    .whereEqualTo("status", "active")
                    .addSnapshotListener((snapshots, error) -> {
                        if (error != null) {
                            Log.e(TAG, "Listen failed: " + error.getMessage(), error);
                            // Show empty state on error
                            updateEmptyState(true);
                            return;
                        }

                        if (snapshots != null && !isFinishing()) {
                            List<RidePost> posts = new ArrayList<>();
                            Map<String, Integer> destCounts = new HashMap<>();
                            boolean hasActivePost = false;
                            String userId = firebaseHelper.getCurrentUserId();

                            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                                try {
                                    RidePost post = doc.toObject(RidePost.class);
                                    if (post != null) {
                                        post.setId(doc.getId());
                                        // Client-side expiry check
                                        if (post.isActive()) {
                                            posts.add(post);

                                            // Count per destination
                                            String dest = post.getDestination();
                                            if (dest != null) {
                                                destCounts.put(dest,
                                                        destCounts.getOrDefault(dest, 0) + 1);
                                            }

                                            // Check if current user has an active post
                                            if (userId != null && userId.equals(post.getUserId())) {
                                                hasActivePost = true;
                                            }
                                        }
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error parsing post: " + doc.getId(), e);
                                }
                            }

                            // Update UI
                            adapter.updatePosts(posts);
                            updateDestinationBadges(destCounts);
                            updateEmptyState(posts.isEmpty());
                            updateActiveCount(posts.size());
                            btnCancelPost.setVisibility(hasActivePost ? View.VISIBLE : View.GONE);
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error setting up listener", e);
        }
    }

    /**
     * Update count badges on destination buttons.
     */
    private void updateDestinationBadges(Map<String, Integer> counts) {
        updateBadge(badgeObs, counts.getOrDefault("OBS", 0));
        updateBadge(badgeBot, counts.getOrDefault("BOT", 0));
        updateBadge(badgeJiit, counts.getOrDefault("JIIT 62", 0));
    }

    private void updateBadge(TextView badge, int count) {
        if (badge == null) return;
        if (count > 0) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(count == 1 ? "1 person" : count + " people");
        } else {
            badge.setVisibility(View.GONE);
        }
    }

    private void updateEmptyState(boolean isEmpty) {
        if (layoutEmptyState != null) {
            layoutEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        }
        if (rvActivePosts != null) {
            rvActivePosts.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
    }

    private void updateActiveCount(int count) {
        if (tvActiveCount == null) return;
        if (count == 0) {
            tvActiveCount.setText("");
        } else if (count == 1) {
            tvActiveCount.setText(getString(R.string.one_person_active));
        } else {
            tvActiveCount.setText(getString(R.string.people_active, count));
        }
    }

    /**
     * Handle one-tap destination button press.
     */
    private void handleDestinationTap(String destination) {
        showSeatPickerDialog(destination);
    }

    /**
     * Show a dialog to select the number of vacant seats before posting.
     */
    private void showSeatPickerDialog(String destination) {
        String[] seatOptions = {"1", "2", "3", "4", "5", "6"};
        new AlertDialog.Builder(this)
                .setTitle("Vacant Seats")
                .setItems(seatOptions, (dialog, which) -> {
                    int seats = which + 1; // index 0 = 1 seat
                    createRidePost(destination, seats);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Create a ride post with the given destination and seat count.
     */
    private void createRidePost(String destination, int vacantSeats) {
        ridePostManager.createPost(currentUserName, currentUserPhone, destination, vacantSeats,
                new RidePostManager.PostCallback() {
                    @Override
                    public void onSuccess(String postId, String dest) {
                        Toast.makeText(MainActivity.this,
                                getString(R.string.post_created, dest),
                                Toast.LENGTH_SHORT).show();
                        navigateToMatching(dest);
                    }

                    @Override
                    public void onRateLimited(long minutesRemaining) {
                        Toast.makeText(MainActivity.this,
                                getString(R.string.rate_limit_error, (int) minutesRemaining),
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onAlreadyActive(String dest) {
                        Toast.makeText(MainActivity.this,
                                getString(R.string.already_active, dest),
                                Toast.LENGTH_SHORT).show();
                        navigateToMatching(dest);
                    }

                    @Override
                    public void onError(String message) {
                        Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    /**
     * Show dialog for entering a custom destination.
     */
    private void showCustomDestinationDialog() {
        CustomDestinationDialog dialog = new CustomDestinationDialog();
        dialog.setOnDestinationEnteredListener((destination, vacantSeats) ->
                createRidePost(destination.toUpperCase(), vacantSeats));
        dialog.show(getSupportFragmentManager(), "custom_destination");
    }

    /**
     * Cancel the current user's active post.
     */
    private void cancelMyPost() {
        ridePostManager.cancelActivePost(new RidePostManager.CancelCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(MainActivity.this,
                        getString(R.string.post_cancelled),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void navigateToMatching(String destination) {
        Intent intent = new Intent(this, MatchingActivity.class);
        intent.putExtra("destination", destination);
        startActivity(intent);
    }

    @Override
    public void onPostClick(RidePost post) {
        navigateToMatching(post.getDestination());
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (postsListener != null) {
            postsListener.remove();
        }
    }
}
