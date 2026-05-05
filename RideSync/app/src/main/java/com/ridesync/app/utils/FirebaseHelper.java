package com.ridesync.app.utils;

import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import com.ridesync.app.models.RidePost;
import com.ridesync.app.models.User;

import java.util.HashMap;
import java.util.Map;

/**
 * Singleton helper class for all Firebase operations.
 * Provides centralized access to Auth and Firestore instances,
 * along with common queries used across the app.
 */
public class FirebaseHelper {

    private static FirebaseHelper instance;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    // Collection names
    public static final String COLLECTION_USERS = "users";
    public static final String COLLECTION_RIDE_POSTS = "ridePosts";

    // Allowed email domain for college restriction
    public static final String ALLOWED_EMAIL_DOMAIN = "@mail.jiit.ac.in";

    // Rate limit: 5 minutes in milliseconds
    public static final long RATE_LIMIT_MS = 5 * 60 * 1000;

    // Post expiry: 30 minutes in milliseconds
    public static final long POST_EXPIRY_MS = 30 * 60 * 1000;

    private FirebaseHelper() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseHelper();
        }
        return instance;
    }

    // --- Auth Operations ---

    public FirebaseAuth getAuth() {
        return auth;
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public String getCurrentUserId() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    public void signOut() {
        auth.signOut();
    }

    /**
     * Validate if the email belongs to the allowed college domain.
     */
    public boolean isValidCollegeEmail(String email) {
        return email != null && email.toLowerCase().endsWith(ALLOWED_EMAIL_DOMAIN.toLowerCase());
    }

    // --- Firestore References ---

    public CollectionReference getUsersCollection() {
        return db.collection(COLLECTION_USERS);
    }

    public CollectionReference getRidePostsCollection() {
        return db.collection(COLLECTION_RIDE_POSTS);
    }

    public DocumentReference getUserDocument(String userId) {
        return getUsersCollection().document(userId);
    }

    // --- User Operations ---

    /**
     * Create or update user profile in Firestore.
     */
    public Task<Void> saveUserProfile(String userId, User user) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", user.getName());
        data.put("email", user.getEmail());
        data.put("phone", user.getPhone());
        data.put("branch", user.getBranch());
        data.put("year", user.getYear());
        data.put("rideCount", user.getRideCount());
        data.put("createdAt", Timestamp.now());
        return getUserDocument(userId).set(data);
    }

    // --- Ride Post Queries ---

    /**
     * Query for all active, non-expired ride posts.
     * Ordered by createdAt descending (most recent first).
     */
    public Query getActivePostsQuery() {
        return getRidePostsCollection()
                .whereEqualTo("status", "active")
                .whereGreaterThan("expiresAt", Timestamp.now())
                .orderBy("expiresAt", Query.Direction.ASCENDING)
                .orderBy("createdAt", Query.Direction.DESCENDING);
    }

    /**
     * Query for active posts filtered by a specific destination.
     */
    public Query getActivePostsByDestination(String destination) {
        return getRidePostsCollection()
                .whereEqualTo("status", "active")
                .whereEqualTo("destination", destination.toUpperCase())
                .whereGreaterThan("expiresAt", Timestamp.now())
                .orderBy("expiresAt", Query.Direction.ASCENDING)
                .orderBy("createdAt", Query.Direction.DESCENDING);
    }

    /**
     * Query for the current user's most recent post (for rate limiting).
     */
    public Query getUserRecentPostQuery(String userId) {
        return getRidePostsCollection()
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(1);
    }

    /**
     * Query for the current user's active post (to check duplicates).
     * Simple query — expiry is checked client-side to avoid needing composite indexes.
     */
    public Query getUserActivePostQuery(String userId) {
        return getRidePostsCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "active");
    }

    /**
     * Create a new ride post document.
     */
    public Task<DocumentReference> createRidePost(RidePost post) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", post.getUserId());
        data.put("userName", post.getUserName());
        data.put("userPhone", post.getUserPhone());
        data.put("destination", post.getDestination().toUpperCase());
        data.put("vacantSeats", post.getVacantSeats());
        data.put("createdAt", Timestamp.now());
        data.put("expiresAt", new Timestamp(
                Timestamp.now().getSeconds() + (POST_EXPIRY_MS / 1000), 0));
        data.put("status", "active");
        return getRidePostsCollection().add(data);
    }

    /**
     * Cancel (deactivate) a ride post.
     */
    public Task<Void> cancelRidePost(String postId) {
        return getRidePostsCollection().document(postId)
                .update("status", "inactive");
    }

    /**
     * Increment the user's ride count (trust indicator).
     */
    public Task<Void> incrementRideCount(String userId) {
        return getUserDocument(userId).update("rideCount",
                com.google.firebase.firestore.FieldValue.increment(1));
    }
}
