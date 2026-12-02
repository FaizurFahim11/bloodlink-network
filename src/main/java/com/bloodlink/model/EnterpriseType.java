package com.bloodlink.model;

import java.util.List;

/** The two kinds of enterprise that collaborate in the BloodLink ecosystem. */
public enum EnterpriseType {
    HOSPITAL("Hospital"),
    BLOOD_BANK("Blood Bank");

    private final String displayName;

    EnterpriseType(String displayName) {
        this.displayName = displayName;
    }

    /** Organizations created automatically for every new enterprise of this type. */
    public List<OrganizationType> getOrganizationTypes() {
        return switch (this) {
            case HOSPITAL -> List.of(OrganizationType.HOSPITAL_ADMIN, OrganizationType.DOCTOR);
            case BLOOD_BANK -> List.of(OrganizationType.BLOOD_BANK_ADMIN, OrganizationType.LAB);
        };
    }

    @Override
    public String toString() {
        return displayName;
    }
}
