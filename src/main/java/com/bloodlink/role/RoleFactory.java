package com.bloodlink.role;

import com.bloodlink.service.Session;
import java.util.List;

/** Creates the Role object that matches a stored RoleType (factory pattern). */
final class RoleFactory {

    private RoleFactory() {
    }

    static Role create(RoleType type) {
        return switch (type) {
            case SYSTEM_ADMIN -> new SystemAdminRole();
            case HOSPITAL_ADMIN -> new HospitalAdminRole();
            case DOCTOR -> new DoctorRole();
            default -> new Role() {
                // Roles whose screens are not built yet still get the shared profile screen.
                @Override
                public RoleType getType() {
                    return type;
                }

                @Override
                protected List<NavItem> workAreas(Session session) {
                    return List.of();
                }
            };
        };
    }
}
