package com.bloodlink.model.workqueue;

import java.util.EnumSet;
import java.util.Set;

/** Inter-enterprise: the hospital administration orders blood products from a blood bank. */
public class BloodSupplyRequest extends WorkRequest {

    private static final Set<RequestStatus> STATUSES = EnumSet.of(RequestStatus.PENDING, RequestStatus.ACCEPTED,
            RequestStatus.READY, RequestStatus.DISPATCHED, RequestStatus.COMPLETED, RequestStatus.REJECTED);

    public BloodSupplyRequest() {
        super(RequestStatus.PENDING);
    }

    @Override
    public RequestType getType() {
        return RequestType.BLOOD_SUPPLY_REQUEST;
    }

    @Override
    public Set<RequestStatus> allowedStatuses() {
        return STATUSES;
    }

    @Override
    public String getRoute() {
        return "Hospital Administration -> Blood Bank Operations";
    }
}
