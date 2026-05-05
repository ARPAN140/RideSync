package com.ridesync.app.models;

/**
 * Simple model to hold a destination name and its active user count.
 * Used to display badges on destination buttons.
 */
public class DestinationCount {

    private String destination;
    private int count;

    public DestinationCount() {}

    public DestinationCount(String destination, int count) {
        this.destination = destination;
        this.count = count;
    }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }

    /**
     * Get display text for the count badge.
     */
    public String getCountText() {
        if (count == 0) return "";
        if (count == 1) return "1 person";
        return count + " people";
    }
}
