package com.bloodlink.model.workqueue;

import java.util.function.Supplier;

/** The four work-request types and the factory used to materialise them from the database. */
public enum RequestType {
    PATIENT_BLOOD_REQUEST("Patient Blood Request", false, PatientBloodRequest::new),
    BLOOD_SUPPLY_REQUEST("Blood Supply Request", true, BloodSupplyRequest::new),
    CROSSMATCH_TEST_REQUEST("Crossmatch Test Request", false, CrossmatchTestRequest::new),
    BLOOD_DELIVERY_REQUEST("Blood Delivery", true, BloodDeliveryRequest::new);

    private final String displayName;
    private final boolean interEnterprise;
    private final Supplier<WorkRequest> factory;

    RequestType(String displayName, boolean interEnterprise, Supplier<WorkRequest> factory) {
        this.displayName = displayName;
        this.interEnterprise = interEnterprise;
        this.factory = factory;
    }

    /** True for requests that cross from one enterprise to another. */
    public boolean isInterEnterprise() {
        return interEnterprise;
    }

    public WorkRequest newInstance() {
        return factory.get();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
