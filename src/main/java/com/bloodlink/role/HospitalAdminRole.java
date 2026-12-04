package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.hospital.ApprovalQueuePanel;
import com.bloodlink.ui.hospital.HospitalDashboardPanel;
import com.bloodlink.ui.hospital.SupplyTrackingPanel;
import com.bloodlink.ui.sysadmin.UserAccountPanel;
import java.util.List;

/** Hospital administrator: approves requests, orders from blood banks, receives deliveries, manages staff. */
public class HospitalAdminRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.HOSPITAL_ADMIN;
    }

    @Override
    protected List<NavItem> workAreas(Session s) {
        return List.of(
                new NavItem("Dashboard", () -> new HospitalDashboardPanel(s)),
                new NavItem("Request Approvals", () -> new ApprovalQueuePanel(s)),
                new NavItem("Orders & Deliveries", () -> new SupplyTrackingPanel(s)),
                new NavItem("Staff Accounts", () -> new UserAccountPanel(s, s.getEnterpriseId())));
    }
}
