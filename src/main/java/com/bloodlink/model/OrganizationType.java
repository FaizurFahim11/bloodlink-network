package com.bloodlink.model;

import com.bloodlink.role.RoleType;

/** Organizations (departments) inside an enterprise and the role their members hold. */
public enum OrganizationType {
    HOSPITAL_ADMIN("Hospital Administration"),
    DOCTOR("Clinical Department"),
    BLOOD_BANK_ADMIN("Blood Bank Operations"),
    LAB("Testing Laboratory");

    private final String defaultName;

    OrganizationType(String defaultName) {
        this.defaultName = defaultName;
    }

    public String getDefaultName() {
        return defaultName;
    }

    /**
     * Role held by members of this organization. Resolved with a switch (not a constructor
     * argument) so the RoleType / EnterpriseType / OrganizationType enums never depend on each
     * other during class initialisation.
     */
    public RoleType getMemberRole() {
        return switch (this) {
            case HOSPITAL_ADMIN -> RoleType.HOSPITAL_ADMIN;
            case DOCTOR -> RoleType.DOCTOR;
            case BLOOD_BANK_ADMIN -> RoleType.BLOOD_BANK_ADMIN;
            case LAB -> RoleType.LAB_TECHNICIAN;
        };
    }

    @Override
    public String toString() {
        return defaultName;
    }
}
