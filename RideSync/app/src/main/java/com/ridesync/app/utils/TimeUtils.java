package com.ridesync.app.utils;

import java.util.concurrent.TimeUnit;

/**
 * Utility class for time-related formatting and calculations.
 */
public class TimeUtils {

    /**
     * Format milliseconds elapsed into a human-readable relative time string.
     *
     * @param timestampMs The timestamp in milliseconds (epoch).
     * @return Relative time string like "just now", "2 min ago", "1 hour ago".
     */
    public static String getRelativeTime(long timestampMs) {
        long now = System.currentTimeMillis();
        long diff = now - timestampMs;

        if (diff < 0) return "just now";

        long seconds = TimeUnit.MILLISECONDS.toSeconds(diff);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(diff);
        long hours = TimeUnit.MILLISECONDS.toHours(diff);

        if (seconds < 60) return "just now";
        if (minutes == 1) return "1 min ago";
        if (minutes < 60) return minutes + " min ago";
        if (hours == 1) return "1 hour ago";
        return hours + " hours ago";
    }

    /**
     * Calculate how many minutes remain in a rate-limit cooldown.
     *
     * @param lastPostTimeMs Timestamp of the last post in milliseconds.
     * @param cooldownMs     Cooldown duration in milliseconds.
     * @return Minutes remaining, or 0 if cooldown has passed.
     */
    public static long getRemainingCooldownMinutes(long lastPostTimeMs, long cooldownMs) {
        long elapsed = System.currentTimeMillis() - lastPostTimeMs;
        long remaining = cooldownMs - elapsed;
        if (remaining <= 0) return 0;
        return TimeUnit.MILLISECONDS.toMinutes(remaining) + 1; // round up
    }

    /**
     * Check if the cooldown period has passed since the last post.
     *
     * @param lastPostTimeMs Timestamp of the last post in milliseconds.
     * @param cooldownMs     Cooldown duration in milliseconds.
     * @return true if cooldown has elapsed and user can post again.
     */
    public static boolean isCooldownPassed(long lastPostTimeMs, long cooldownMs) {
        return (System.currentTimeMillis() - lastPostTimeMs) >= cooldownMs;
    }

    /**
     * Check if a timestamp (in milliseconds) represents an expired post.
     *
     * @param expiresAtMs Expiry timestamp in milliseconds.
     * @return true if the current time is past the expiry time.
     */
    public static boolean isExpired(long expiresAtMs) {
        return System.currentTimeMillis() > expiresAtMs;
    }
}
