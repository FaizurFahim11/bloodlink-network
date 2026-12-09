package com.bloodlink.role;

/** Creates the Role object that matches a stored RoleType (factory pattern). */
final class RoleFactory {

    private RoleFactory() {
    }

    static Role create(RoleType type) {
        return switch (type) {
            case SYSTEM_ADMIN -> new SystemAdminRole();
            case HOSPITAL_ADMIN -> new HospitalAdminRole();
            case DOCTOR -> new DoctorRole();
            case BLOOD_BANK_ADMIN -> new BloodBankAdminRole();
            case LAB_TECHNICIAN -> new LabTechnicianRole();
        };
    }
}
