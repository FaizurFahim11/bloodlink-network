package com.bloodlink.model.workqueue;

import java.util.EnumSet;
import java.util.Set;

/** Intra-enterprise: blood bank operations asks the lab to select and crossmatch compatible units. */
public class CrossmatchTestRequest extends WorkRequest {

    private static final Set<RequestStatus> STATUSES = EnumSet.of(RequestStatus.PENDING, RequestStatus.IN_PROGRESS,
            RequestStatus.COMPLETED, RequestStatus.FAILED);

    public CrossmatchTestRequest() {
        super(RequestStatus.PENDING);
    }

    @Override
    public RequestType getType() {
        return RequestType.CROSSMATCH_TEST_REQUEST;
    }

    @Override
    public Set<RequestStatus> allowedStatuses() {
        return STATUSES;
    }

    @Override
    public String getRoute() {
        return "Blood Bank Operations -> Testing Laboratory";
    }
}
