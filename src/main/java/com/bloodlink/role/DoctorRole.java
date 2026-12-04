package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.doctor.BloodRequestPanel;
import com.bloodlink.ui.doctor.PatientPanel;
import java.util.List;

/** Normal hospital role: manages patients and raises blood requests. */
public class DoctorRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.DOCTOR;
    }

    @Override
    protected List<NavItem> workAreas(Session s) {
        return List.of(
                new NavItem("Blood Requests", () -> new BloodRequestPanel(s)),
                new NavItem("Patients", () -> new PatientPanel(s)));
    }
}
