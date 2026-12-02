package com.bloodlink.model.workqueue;

import java.util.EnumSet;
import java.util.Set;

/** Inter-enterprise: the blood bank ships reserved units and the hospital confirms receipt. */
public class BloodDeliveryRequest extends WorkRequest {

    private static final Set<RequestStatus> STATUSES = EnumSet.of(RequestStatus.IN_TRANSIT, RequestStatus.RECEIVED);

    public BloodDeliveryRequest() {
        super(RequestStatus.IN_TRANSIT);
    }

    @Override
    public RequestType getType() {
        return RequestType.BLOOD_DELIVERY_REQUEST;
    }

    @Override
    public Set<RequestStatus> allowedStatuses() {
        return STATUSES;
    }

    @Override
    public String getRoute() {
        return "Blood Bank Operations -> Hospital Administration";
    }
}
