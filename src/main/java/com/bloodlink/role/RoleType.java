package com.bloodlink.role;

import com.bloodlink.model.EnterpriseType;

/** All roles in the system: 1 ecosystem admin, 2 enterprise admins and 2 normal roles. */
public enum RoleType {
    SYSTEM_ADMIN("System Administrator", true),
    HOSPITAL_ADMIN("Hospital Administrator", true),
    DOCTOR("Doctor", false),
    BLOOD_BANK_ADMIN("Blood Bank Administrator", true),
    LAB_TECHNICIAN("Lab Technician", false);

    private final String displayName;
    private final boolean admin;
    RoleType(String displayName, boolean admin) {
        this.displayName = displayName;
        this.admin = admin;
    }

    public boolean isAdmin() {
        return admin;
    }

    /** Enterprise type this role belongs to; null for the ecosystem-level system admin. */
    public EnterpriseType getEnterpriseType() {
        return switch (this) {
            case SYSTEM_ADMIN -> null;
            case HOSPITAL_ADMIN, DOCTOR -> EnterpriseType.HOSPITAL;
            case BLOOD_BANK_ADMIN, LAB_TECHNICIAN -> EnterpriseType.BLOOD_BANK;
        };
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
