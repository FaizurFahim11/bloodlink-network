package com.bloodlink.model;

/** Life-cycle of a blood unit in the blood bank. */
public enum UnitStatus {
    QUARANTINE("Quarantine (awaiting screening)"),
    AVAILABLE("Available"),
    RESERVED("Reserved (crossmatched)"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered to hospital"),
    DISCARDED("Discarded");

    private final String displayName;

    UnitStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
