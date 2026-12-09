package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.lab.CrossmatchQueuePanel;
import com.bloodlink.ui.lab.ScreeningPanel;
import java.util.List;

/** Normal blood bank role: screens new units and performs crossmatch testing. */
public class LabTechnicianRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.LAB_TECHNICIAN;
    }

    @Override
    protected List<NavItem> workAreas(Session s) {
        return List.of(
                new NavItem("Crossmatch Queue", () -> new CrossmatchQueuePanel(s)),
                new NavItem("Unit Screening", () -> new ScreeningPanel(s)));
    }
}
