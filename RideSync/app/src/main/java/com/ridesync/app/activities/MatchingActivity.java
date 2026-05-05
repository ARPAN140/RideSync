package com.ridesync.app.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import com.ridesync.app.R;
import com.ridesync.app.adapters.MatchingAdapter;
import com.ridesync.app.models.RidePost;
import com.ridesync.app.utils.FirebaseHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Matching View Activity.
 * Shows all active users heading to the same destination, filtered in real-time.
 */
public class MatchingActivity extends AppCompatActivity {

    private static final String TAG = "MatchingActivity";

    private TextView tvDestinationName, tvMatchCount;
    private RecyclerView rvMatchingUsers;
    private LinearLayout layoutEmptyMatching;
    private ProgressBar progressMatching;

    private MatchingAdapter adapter;
    private FirebaseHelper firebaseHelper;
    private ListenerRegistration matchingListener;
    private String destination;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_matching);

        firebaseHelper = FirebaseHelper.getInstance();

        // Get destination from intent
        destination = getIntent().getStringExtra("destination");
        if (destination == null || destination.isEmpty()) {
            finish();
            return;
        }

        try {
            initViews();
            setupRecyclerView();
            setupListeners();
            startRealtimeMatching();
        } catch (Exception e) {
            Log.e(TAG, "Error initializing MatchingActivity", e);
        }
    }

    private void initViews() {
        tvDestinationName = findViewById(R.id.tv_destination_name);
        tvMatchCount = findViewById(R.id.tv_match_count);
        rvMatchingUsers = findViewById(R.id.rv_matching_users);
        layoutEmptyMatching = findViewById(R.id.layout_empty_matching);
        progressMatching = findViewById(R.id.progress_matching);

        tvDestinationName.setText(destination);
        progressMatching.setVisibility(View.VISIBLE);
    }

    private void setupRecyclerView() {
        adapter = new MatchingAdapter(destination);
        rvMatchingUsers.setLayoutManager(new LinearLayoutManager(this));
        rvMatchingUsers.setAdapter(adapter);
    }

    private void setupListeners() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
    }

    /**
     * Start real-time Firestore listener filtered by this destination.
     * Uses simple query without needing composite indexes.
     */
    private void startRealtimeMatching() {
        try {
            // Simple query - filter by status and destination only
            matchingListener = firebaseHelper.getRidePostsCollection()
                    .whereEqualTo("status", "active")
                    .whereEqualTo("destination", destination.toUpperCase())
                    .addSnapshotListener((snapshots, error) -> {
                        if (progressMatching != null) {
                            progressMatching.setVisibility(View.GONE);
                        }

                        if (error != null) {
                            Log.e(TAG, "Matching listen failed: " + error.getMessage(), error);
                            return;
                        }

                        if (snapshots != null && !isFinishing()) {
                            List<RidePost> matchedPosts = new ArrayList<>();

                            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                                try {
                                    RidePost post = doc.toObject(RidePost.class);
                                    if (post != null) {
                                        post.setId(doc.getId());
                                        if (post.isActive()) {
                                            matchedPosts.add(post);
                                        }
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error parsing post", e);
                                }
                            }

                            // Update UI
                            adapter.updatePosts(matchedPosts);
                            int count = adapter.getActiveCount();

                            if (tvMatchCount != null) {
                                if (count == 0) {
                                    tvMatchCount.setVisibility(View.GONE);
                                } else {
                                    tvMatchCount.setVisibility(View.VISIBLE);
                                    tvMatchCount.setText(count == 1 ? "1 person" : count + " people");
                                }
                            }

                            if (count == 0) {
                                if (layoutEmptyMatching != null) layoutEmptyMatching.setVisibility(View.VISIBLE);
                                if (rvMatchingUsers != null) rvMatchingUsers.setVisibility(View.GONE);
                            } else {
                                if (layoutEmptyMatching != null) layoutEmptyMatching.setVisibility(View.GONE);
                                if (rvMatchingUsers != null) rvMatchingUsers.setVisibility(View.VISIBLE);
                            }
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Error setting up matching listener", e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (matchingListener != null) {
            matchingListener.remove();
        }
    }
}
