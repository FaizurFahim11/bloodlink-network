package com.bloodlink.ui.components;

import com.bloodlink.model.UnitStatus;
import com.bloodlink.model.Urgency;
import com.bloodlink.model.workqueue.RequestStatus;
import java.awt.Color;

/** Maps status enums to the colour used for them throughout the UI. */
public final class StatusColors {

    private StatusColors() {
    }

    public static Color colorFor(Object value) {
        if (value instanceof RequestStatus s) {
            return switch (s) {
                case PENDING -> UiTheme.WARNING;
                case APPROVED, ACCEPTED, IN_PROGRESS, READY -> UiTheme.INFO;
                case DISPATCHED, IN_TRANSIT -> new Color(0x6A, 0x1B, 0x9A);
                case RECEIVED, COMPLETED, FULFILLED -> UiTheme.SUCCESS;
                case REJECTED, FAILED -> UiTheme.DANGER;
                case CANCELLED -> UiTheme.MUTED;
            };
        }
        if (value instanceof UnitStatus s) {
            return switch (s) {
                case QUARANTINE -> UiTheme.WARNING;
                case AVAILABLE -> UiTheme.SUCCESS;
                case RESERVED -> UiTheme.INFO;
                case DISPATCHED, DELIVERED -> new Color(0x6A, 0x1B, 0x9A);
                case DISCARDED -> UiTheme.MUTED;
            };
        }
        if (value instanceof Urgency u) {
            return switch (u) {
                case ROUTINE -> UiTheme.NEUTRAL;
                case URGENT -> UiTheme.WARNING;
                case EMERGENCY -> UiTheme.DANGER;
            };
        }
        return null;
    }
}
