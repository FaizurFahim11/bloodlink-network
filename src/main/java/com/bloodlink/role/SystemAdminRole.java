package com.bloodlink.role;

import com.bloodlink.service.Session;
import com.bloodlink.ui.sysadmin.EnterprisePanel;
import com.bloodlink.ui.sysadmin.NetworkPanel;
import com.bloodlink.ui.sysadmin.SystemDashboardPanel;
import com.bloodlink.ui.sysadmin.UserAccountPanel;
import java.util.List;

/** Ecosystem administrator: configures networks, enterprises and all user accounts. */
public class SystemAdminRole extends Role {

    @Override
    public RoleType getType() {
        return RoleType.SYSTEM_ADMIN;
    }

    @Override
    protected List<NavItem> workAreas(Session s) {
        return List.of(
                new NavItem("Dashboard", () -> new SystemDashboardPanel(s)),
                new NavItem("Networks", () -> new NetworkPanel(s)),
                new NavItem("Enterprises", () -> new EnterprisePanel(s)),
                new NavItem("User Accounts", () -> new UserAccountPanel(s, null)));
    }
}
