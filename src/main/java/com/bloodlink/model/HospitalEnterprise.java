package com.bloodlink.model;

/** Hospital: treats patients and raises demand for blood products. */
public class HospitalEnterprise extends Enterprise {

    @Override
    public EnterpriseType getType() {
        return EnterpriseType.HOSPITAL;
    }

    @Override
    public String getMission() {
        return "Diagnoses patients, raises clinically approved blood requests and confirms safe receipt.";
    }
}
