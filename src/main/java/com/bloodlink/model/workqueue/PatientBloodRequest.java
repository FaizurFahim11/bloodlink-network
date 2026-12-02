package com.bloodlink.model.workqueue;

import java.util.EnumSet;
import java.util.Set;

/** Intra-enterprise: a doctor asks the hospital administration to source blood for a patient. */
public class PatientBloodRequest extends WorkRequest {

    private static final Set<RequestStatus> STATUSES = EnumSet.of(RequestStatus.PENDING, RequestStatus.APPROVED,
            RequestStatus.REJECTED, RequestStatus.CANCELLED, RequestStatus.FULFILLED, RequestStatus.FAILED);

    public PatientBloodRequest() {
        super(RequestStatus.PENDING);
    }

    @Override
    public RequestType getType() {
        return RequestType.PATIENT_BLOOD_REQUEST;
    }

    @Override
    public Set<RequestStatus> allowedStatuses() {
        return STATUSES;
    }

    @Override
    public String getRoute() {
        return "Doctor -> Hospital Administration";
    }
}
