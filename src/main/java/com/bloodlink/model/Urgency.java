package com.bloodlink.model;

/** Clinical urgency of a blood request. */
public enum Urgency {
    ROUTINE("Routine"),
    URGENT("Urgent"),
    EMERGENCY("Emergency");

    private final String displayName;

    Urgency(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
