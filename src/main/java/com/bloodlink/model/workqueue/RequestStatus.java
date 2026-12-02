package com.bloodlink.model.workqueue;

/** Status values used across the work-request life-cycles. */
public enum RequestStatus {
    PENDING("Pending", false),
    APPROVED("Approved", false),
    ACCEPTED("Accepted", false),
    IN_PROGRESS("In Progress", false),
    READY("Ready to Dispatch", false),
    DISPATCHED("Dispatched", false),
    IN_TRANSIT("In Transit", false),
    RECEIVED("Received", true),
    COMPLETED("Completed", true),
    FULFILLED("Fulfilled", true),
    REJECTED("Rejected", true),
    FAILED("Failed", true),
    CANCELLED("Cancelled", true);

    private final String displayName;
    private final boolean terminal;

    RequestStatus(String displayName, boolean terminal) {
        this.displayName = displayName;
        this.terminal = terminal;
    }

    /** Terminal statuses close the request (no further action possible). */
    public boolean isTerminal() {
        return terminal;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
