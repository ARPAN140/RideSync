package com.ridesync.app.utils;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import com.ridesync.app.models.RidePost;

/**
 * Manages ride post creation with rate limiting and validation.
 * Handles one-tap posting for preset destinations and custom destinations.
 */
public class RidePostManager {

    private static final String TAG = "RidePostManager";
    private final FirebaseHelper firebaseHelper;

    public interface PostCallback {
        void onSuccess(String postId, String destination);
        void onRateLimited(long minutesRemaining);
        void onAlreadyActive(String destination);
        void onError(String message);
    }

    public RidePostManager() {
        this.firebaseHelper = FirebaseHelper.getInstance();
    }

    /**
     * Create a ride post for the given destination.
     * Performs rate limiting and duplicate checks before creating.
     *
     * @param userName    Current user's display name.
     * @param userPhone   Current user's phone number.
     * @param destination The destination name.
     * @param callback    Callback for result handling.
     */
    public void createPost(String userName, String userPhone, String destination,
                           int vacantSeats, PostCallback callback) {
        String userId = firebaseHelper.getCurrentUserId();
        if (userId == null) {
            callback.onError("You must be signed in to post.");
            return;
        }

        if (destination == null || destination.trim().isEmpty()) {
            callback.onError("Destination cannot be empty.");
            return;
        }

        String normalizedDest = destination.trim().toUpperCase();

        // Step 1: Check for active duplicate
        checkForActiveDuplicate(userId, normalizedDest, userName, userPhone, vacantSeats, callback);
    }

    private void checkForActiveDuplicate(String userId, String destination,
                                          String userName, String userPhone,
                                          int vacantSeats, PostCallback callback) {
        firebaseHelper.getUserActivePostQuery(userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        // Check if any active post is for the same destination
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            String existingDest = doc.getString("destination");
                            if (destination.equals(existingDest)) {
                                callback.onAlreadyActive(destination);
                                return;
                            }
                        }
                        // Has active post for different destination — cancel it first
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            firebaseHelper.cancelRidePost(doc.getId());
                        }
                    }
                    // Step 2: Check rate limit
                    checkRateLimit(userId, destination, userName, userPhone, vacantSeats, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking active posts", e);
                    // Proceed anyway to not block user
                    checkRateLimit(userId, destination, userName, userPhone, vacantSeats, callback);
                });
    }

    private void checkRateLimit(String userId, String destination,
                                String userName, String userPhone,
                                int vacantSeats, PostCallback callback) {
        firebaseHelper.getUserRecentPostQuery(userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentSnapshot lastPost = querySnapshot.getDocuments().get(0);
                        Timestamp lastCreatedAt = lastPost.getTimestamp("createdAt");

                        if (lastCreatedAt != null) {
                            long lastPostTimeMs = lastCreatedAt.toDate().getTime();
                            if (!TimeUtils.isCooldownPassed(lastPostTimeMs,
                                    FirebaseHelper.RATE_LIMIT_MS)) {
                                long remaining = TimeUtils.getRemainingCooldownMinutes(
                                        lastPostTimeMs, FirebaseHelper.RATE_LIMIT_MS);
                                callback.onRateLimited(remaining);
                                return;
                            }
                        }
                    }
                    // All checks passed — create the post
                    executeCreatePost(userId, userName, userPhone, destination, vacantSeats, callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error checking rate limit", e);
                    // Proceed anyway
                    executeCreatePost(userId, userName, userPhone, destination, vacantSeats, callback);
                });
    }

    private void executeCreatePost(String userId, String userName, String userPhone,
                                   String destination, int vacantSeats, PostCallback callback) {
        RidePost post = new RidePost();
        post.setUserId(userId);
        post.setUserName(userName);
        post.setUserPhone(userPhone);
        post.setDestination(destination);
        post.setVacantSeats(vacantSeats);
        post.setStatus("active");

        firebaseHelper.createRidePost(post)
                .addOnSuccessListener(docRef -> {
                    Log.d(TAG, "Post created: " + docRef.getId());
                    // Increment ride count for trust indicator
                    firebaseHelper.incrementRideCount(userId);
                    callback.onSuccess(docRef.getId(), destination);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating post", e);
                    callback.onError("Failed to create post. Please try again.");
                });
    }

    /**
     * Cancel the user's current active post.
     */
    public void cancelActivePost(CancelCallback callback) {
        String userId = firebaseHelper.getCurrentUserId();
        if (userId == null) {
            callback.onError("You must be signed in.");
            return;
        }

        firebaseHelper.getUserActivePostQuery(userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        callback.onError("No active post to cancel.");
                        return;
                    }
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        firebaseHelper.cancelRidePost(doc.getId());
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    callback.onError("Failed to cancel post.");
                });
    }

    public interface CancelCallback {
        void onSuccess();
        void onError(String message);
    }
}
